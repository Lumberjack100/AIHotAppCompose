package com.aihot.app.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KtorAiHotApiTest {
    @Test
    fun requestAddsBrowserUserAgentAndJsonAcceptHeader() = runTest {
        val requests = mutableListOf<String>()
        val engine = MockEngine { request ->
            requests += request.headers[HttpHeaders.UserAgent].orEmpty()
            respondJson(ITEMS_JSON)
        }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        api.getItems()

        val userAgent = requests.single()
        assertNotEquals("", userAgent)
        assertNotEquals("Ktor client", userAgent)
        assertTrue(userAgent.contains("Mozilla/5.0"))
        assertTrue(engine.requestHistory.single().headers[HttpHeaders.Accept].orEmpty().contains("application/json"))
    }

    @Test
    fun itemQueryEncodesFullQueryAndRawCursor() = runTest {
        val engine = MockEngine { respondJson(ITEMS_JSON) }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))
        val cursor = "opaque/token=="

        api.getItems(
            ItemQuery(
                mode = ItemMode.SELECTED,
                category = "ai-models",
                take = 50,
                q = "OpenAI",
                cursor = cursor,
            ),
        )

        val parameters = engine.requestHistory.single().url.parameters
        assertEquals("selected", parameters["mode"])
        assertEquals("ai-models", parameters["category"])
        assertEquals("50", parameters["take"])
        assertEquals("OpenAI", parameters["q"])
        assertEquals(cursor, parameters["cursor"])
    }

    @Test
    fun itemQueryOmitsEmptyDimensionsWhenOnlyTakeIsSpecified() = runTest {
        val engine = MockEngine { respondJson(ITEMS_JSON) }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        api.getItems(ItemQuery(take = 20))

        val parameters = engine.requestHistory.single().url.parameters
        assertEquals("20", parameters["take"])
        assertEquals(null, parameters["mode"])
        assertEquals(null, parameters["category"])
        assertEquals(null, parameters["since"])
        assertEquals(null, parameters["q"])
        assertEquals(null, parameters["cursor"])
    }

    @Test
    fun itemRequestSendsIfNoneMatchAndReturnsNotModifiedWithoutParsingBody() = runTest {
        val engine = MockEngine { request ->
            assertEquals("W/\"items-test\"", request.headers["If-None-Match"])
            respond("not-json", status = HttpStatusCode.NotModified)
        }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        val response = api.getItems(etag = "W/\"items-test\"")

        assertEquals(ItemListResponse.NotModified, response)
    }

    @Test
    fun itemSuccessReturnsBodyAndEtag() = runTest {
        val engine = MockEngine {
            respondJson(
                content = ITEMS_JSON,
                extraHeaders = mapOf("ETag" to "W/\"items-next\""),
            )
        }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        val response = api.getItems()

        assertTrue(response is ItemListResponse.Success)
        val success = response as ItemListResponse.Success
        assertEquals(2, success.body.count)
        assertEquals("item-1", success.body.items.first().id)
        assertEquals("OpenAI Blog", success.body.items.first().source)
        assertEquals("W/\"items-next\"", success.etag)
    }

    @Test
    fun unknownDtoFieldsAreIgnored() = runTest {
        val engine = MockEngine { respondJson(DAILY_JSON_WITH_UNKNOWN_FIELD) }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        val response = api.getLatestDaily()

        assertEquals("2026-06-01", response.date)
        assertEquals("今日要闻", response.lead?.title)
    }

    @Test
    fun getDailyUsesIsoDatePath() = runTest {
        val engine = MockEngine { respondJson(DAILY_JSON) }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        api.getDaily(LocalDate(2026, 6, 1))

        assertEquals("/api/public/daily/2026-06-01", engine.requestHistory.single().url.encodedPath)
    }

    @Test
    fun dailyNotFoundMapsToNotFound() = runTest {
        val engine = MockEngine {
            respond("{}", status = HttpStatusCode.NotFound)
        }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        assertThrows<AiHotApiException.NotFound> {
            api.getLatestDaily()
        }
        assertEquals(1, engine.requestHistory.size)
    }

    @Test
    fun badRequestMapsToBadRequest() = runTest {
        val engine = MockEngine {
            respond("{}", status = HttpStatusCode.BadRequest)
        }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        assertThrows<AiHotApiException.BadRequest> {
            api.getItems()
        }
    }

    @Test
    fun rateLimitMapsToRateLimitedAfterRetries() = runTest {
        val engine = MockEngine {
            respond("{}", status = HttpStatusCode.ServiceUnavailable)
        }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        assertThrows<AiHotApiException.RateLimited> {
            api.getItems()
        }
        assertEquals(3, engine.requestHistory.size)
    }

    @Test
    fun rateLimitRetryCanEventuallySucceed() = runTest {
        var attempts = 0
        val engine = MockEngine {
            attempts += 1
            if (attempts == 1) {
                respond("{}", status = HttpStatusCode.ServiceUnavailable)
            } else {
                respondJson(ITEMS_JSON)
            }
        }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        val response = api.getItems()

        assertTrue(response is ItemListResponse.Success)
        assertEquals(2, attempts)
    }

    @Test
    fun notFoundDoesNotTriggerRateLimitRetry() = runTest {
        val engine = MockEngine {
            respond("{}", status = HttpStatusCode.NotFound)
        }
        val api = KtorAiHotApi(createAiHotHttpClient(engine, retryDelay = {}))

        assertThrows<AiHotApiException.NotFound> {
            api.getItems()
        }
        assertEquals(1, engine.requestHistory.size)
    }

    private inline fun <reified T : Throwable> assertThrows(block: () -> Unit): T {
        val error = runCatching(block).exceptionOrNull()
        assertNotNull(error)
        assertTrue(error is T)
        return error as T
    }
}

private fun MockRequestHandleScope.respondJson(
    content: String,
    status: HttpStatusCode = HttpStatusCode.OK,
    extraHeaders: Map<String, String> = emptyMap(),
) = respond(
    content = content,
    status = status,
    headers = headers {
        append(HttpHeaders.ContentType, "application/json")
        extraHeaders.forEach { (name, value) ->
            append(name, value)
        }
    },
)

private const val ITEMS_JSON = """
{
  "count": 2,
  "hasNext": true,
  "nextCursor": "eyJwdWJsaXNoZWRBdCI6...",
  "items": [
    {
      "id": "item-1",
      "title": "OpenAI 发布新一代推理模型",
      "title_en": "OpenAI releases next-gen reasoning model",
      "url": "https://openai.com/blog/example",
      "source": "OpenAI Blog",
      "publishedAt": "2026-06-01T12:00:00Z",
      "summary": "模型能力进一步增强。",
      "category": "ai-models"
    },
    {
      "id": "item-2",
      "title": "Claude 更新工作流能力",
      "title_en": null,
      "url": "https://anthropic.com/news/example",
      "source": "Anthropic",
      "publishedAt": null,
      "summary": null,
      "category": "ai-products"
    }
  ]
}
"""

private const val DAILY_JSON = """
{
  "date": "2026-06-01",
  "generatedAt": "2026-06-01T23:00:00Z",
  "windowStart": "2026-06-01T00:00:00Z",
  "windowEnd": "2026-06-01T23:00:00Z",
  "lead": {
    "title": "今日要闻",
    "leadParagraph": "推理模型集体上新。"
  },
  "sections": [
    {
      "label": "模型发布/更新",
      "items": [
        {
          "title": "OpenAI 发布新一代推理模型",
          "summary": "模型能力进一步增强。",
          "sourceUrl": "https://openai.com/blog/example",
          "sourceName": "OpenAI Blog"
        }
      ]
    }
  ],
  "flashes": [
    {
      "title": "AI 公司完成新融资",
      "sourceName": "TechCrunch",
      "sourceUrl": "https://techcrunch.com/example",
      "publishedAt": "2026-06-01T10:00:00Z"
    }
  ]
}
"""

private const val DAILY_JSON_WITH_UNKNOWN_FIELD = """
{
  "date": "2026-06-01",
  "generatedAt": "2026-06-01T23:00:00Z",
  "unexpectedTopLevel": true,
  "lead": {
    "title": "今日要闻",
    "leadParagraph": "推理模型集体上新。",
    "extra": "ignored"
  },
  "sections": [],
  "flashes": []
}
"""

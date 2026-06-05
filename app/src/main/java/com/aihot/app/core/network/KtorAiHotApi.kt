package com.aihot.app.core.network

import com.aihot.app.core.network.dto.DailyEntriesDto
import com.aihot.app.core.network.dto.DailyReportDto
import com.aihot.app.core.network.dto.ItemListDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.headers
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate

private const val HEADER_ETAG = "ETag"
private const val HEADER_IF_NONE_MATCH = "If-None-Match"

/**
 * [AiHotApi] 的 Ktor 实现。
 *
 * 只负责传输：发请求、按状态码分流、把响应反序列化成 DTO。各端点共用 [execute] 做异常收口，
 * `/items` 额外承载 ETag/304 缓存语义（见 [getItems]）。注入的 [client] 已在 [createAiHotHttpClient]
 * 里配好浏览器 UA、JSON 协商与限流重试。
 */
class KtorAiHotApi(
    private val client: HttpClient,
) : AiHotApi {
    override suspend fun getLatestDaily(): DailyReportDto =
        executeJson {
            client.get("/api/public/daily")
        }

    override suspend fun getDaily(date: LocalDate): DailyReportDto =
        executeJson {
            client.get("/api/public/daily/$date")
        }

    override suspend fun getDailies(take: Int): DailyEntriesDto =
        executeJson {
            client.get("/api/public/dailies") {
                parameter("take", take)
            }
        }

    /**
     * 只发送有意义的 query 维度，并保持 cursor / ETag 语义原样透传。
     *
     * `If-None-Match` 原样回传：ETag 是按 query 组合各自计算的，不能跨 query 复用。
     * 命中 304 时在调用 `.body()` 之前就返回——304 的 body 为空，强行解析会把
     * 一次有效的缓存命中错当成反序列化失败。
     */
    override suspend fun getItems(
        query: ItemQuery,
        etag: String?,
    ): ItemListResponse = execute {
        val response = client.get("/api/public/items") {
            encodeItemQuery(query)
            if (etag != null) {
                header(HEADER_IF_NONE_MATCH, etag)
            }
        }

        when (response.status) {
            HttpStatusCode.NotModified -> ItemListResponse.NotModified
            HttpStatusCode.OK -> ItemListResponse.Success(
                body = response.body<ItemListDto>(),
                etag = response.headers[HEADER_ETAG],
            )
            else -> throw response.toApiException()
        }
    }

    /** 2xx 直接反序列化为 [T]，其余状态码统一映射成 [AiHotApiException]。供 daily 系列端点复用。 */
    private suspend inline fun <reified T> executeJson(
        crossinline block: suspend () -> HttpResponse,
    ): T = execute {
        val response = block()
        if (response.status.value in 200..299) {
            response.body()
        } else {
            throw response.toApiException()
        }
    }

    /**
     * 统一异常收口：业务异常原样上抛，底层 [IOException]（断网、超时等）归一为
     * [AiHotApiException.Network]。[CancellationException] 必须重新抛出，否则会吞掉协程取消。
     */
    private suspend fun <T> execute(block: suspend () -> T): T =
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (error: AiHotApiException) {
            throw error
        } catch (error: IOException) {
            throw AiHotApiException.Network(error)
        }

    /**
     * 把 [ItemQuery] 编码进 `/items` 的 query 参数。
     *
     * 为空（null）的维度一律不出现在 query string 中，依赖服务端默认值（契约约定 `mode`
     * 默认 `selected`、`since` 默认最近 7 天）。`mode=selected` 作为默认值有意省略——
     * 但仅当这是「纯默认精选流」请求时；一旦带了 category/since/cursor/q 等非默认筛选，
     * 就显式回传 `mode`，以匹配 API 契约里「完整 query」示例并让 ETag 缓存 key 稳定区分。
     * `cursor` 原样回传，不做任何解析或递增。
     */
    private fun io.ktor.client.request.HttpRequestBuilder.encodeItemQuery(query: ItemQuery) {
        if (query.mode != ItemMode.SELECTED || query.hasNonDefaultFilter()) {
            parameter("mode", query.mode.apiValue)
        }
        query.category?.let { parameter("category", it) }
        query.since?.let { parameter("since", it) }
        parameter("take", query.take)
        query.cursor?.let { parameter("cursor", it) }
        query.q?.let { parameter("q", it) }
    }

    /** 除 `mode` 外是否带了任意非默认筛选维度，用于决定是否需要显式回传 `mode`。 */
    private fun ItemQuery.hasNonDefaultFilter(): Boolean =
        category != null || since != null || cursor != null || q != null

    /**
     * 按 HTTP 状态码映射为类型化业务异常。
     *
     * 429 与 503 都归为 [AiHotApiException.RateLimited]：服务端当前用 503 表达限流，
     * 429 预留给未来同义行为，调用方对两者的处理一致。
     */
    private fun HttpResponse.toApiException(): AiHotApiException =
        when (status) {
            HttpStatusCode.BadRequest -> AiHotApiException.BadRequest()
            HttpStatusCode.NotFound -> AiHotApiException.NotFound()
            HttpStatusCode.TooManyRequests,
            HttpStatusCode.ServiceUnavailable,
            -> AiHotApiException.RateLimited()
            else -> AiHotApiException.Unexpected(status.value)
        }
}

package com.aihot.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.accept
import io.ktor.client.request.header
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

/** AI HOT 公开 API 的固定 base URL，全局唯一来源。 */
const val AI_HOT_BASE_URL = "https://aihot.virxact.com"

/**
 * AI HOT 公开 API（`/api/public/` 下各端点）要求携带的浏览器型 User-Agent。
 *
 * 服务端对默认客户端 UA 会直接返回 **403**，因此这个常量集中放在此处，
 * 不要在各调用点被「顺手清理」掉。
 */
const val AI_HOT_BROWSER_USER_AGENT =
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) " +
        "AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/125.0.0.0 Safari/537.36"

/**
 * 创建生产用 [HttpClient]（OkHttp 引擎）。
 *
 * @param enableLogging 是否安装 Ktor Logging；只在 Debug 包传 `true`，避免生产泄露请求内容。
 */
fun createAiHotHttpClient(enableLogging: Boolean = false): HttpClient =
    HttpClient(OkHttp) {
        configureAiHotClient(enableLogging)
    }

/**
 * 创建可注入引擎的 [HttpClient]，主要给单元测试用 `MockEngine` 替换真实网络。
 *
 * @param engine 自定义 Ktor 引擎（测试传 `MockEngine`）。
 * @param enableLogging 是否安装 Ktor Logging。
 * @param retryDelay 重试等待实现；测试可传空实现 `{}` 跳过真实退避延迟，避免拖慢用例。
 */
fun createAiHotHttpClient(
    engine: HttpClientEngine,
    enableLogging: Boolean = false,
    retryDelay: suspend (Long) -> Unit = { delay(it) },
): HttpClient = HttpClient(engine) {
    configureAiHotClient(enableLogging, retryDelay)
}

/** 应用 AI HOT 客户端的统一配置：base URL、浏览器 UA、JSON 协商、限流重试与按需日志。 */
private fun HttpClientConfig<*>.configureAiHotClient(
    enableLogging: Boolean,
    retryDelay: suspend (Long) -> Unit = { delay(it) },
) {
    expectSuccess = false

    defaultRequest {
        url(AI_HOT_BASE_URL)
        header(HttpHeaders.UserAgent, AI_HOT_BROWSER_USER_AGENT)
        accept(ContentType.Application.Json)
    }

    install(ContentNegotiation) {
        // ignoreUnknownKeys：公开 API 后续新增字段时不应让旧客户端反序列化失败，
        // 体现「API shape 变化不击穿到客户端」的三层模型分离原则。
        json(
            Json {
                ignoreUnknownKeys = true
            },
        )
    }

    // 仅对 429/503 做有限重试并退避（1s→2s）：这两种状态是服务端限流信号，
    // 退避后再试可避免立刻重试继续踩限流；其它错误不重试，直接交给上层做错误映射。
    install(HttpRequestRetry) {
        maxRetries = 2
        retryIf { _, response ->
            response.status == HttpStatusCode.TooManyRequests ||
                response.status == HttpStatusCode.ServiceUnavailable
        }
        delayMillis { retry ->
            if (retry <= 1) 1_000L else 2_000L
        }
        delay(retryDelay)
    }

    if (enableLogging) {
        install(Logging) {
            level = LogLevel.HEADERS
        }
    }
}

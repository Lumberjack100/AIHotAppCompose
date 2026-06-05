package com.aihot.app.core.network

/**
 * AI HOT 公开 API 调用的类型化错误。
 *
 * `/daily` 的 404 通常意味着该期日报尚未生成（上层据此回落昨日）。服务端当前用 503
 * 表达限流，429 预留给未来同义行为，因此两者都映射为 [RateLimited]。
 */
sealed class AiHotApiException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    /** 400：请求参数非法。 */
    class BadRequest : AiHotApiException("Request parameters are invalid.")

    /** 404：资源不存在；对 `/daily` 常表示当期日报未生成。 */
    class NotFound : AiHotApiException("Requested resource was not found.")

    /** 429/503：触发服务端限流。 */
    class RateLimited : AiHotApiException("AI HOT API rate limit was reached.")

    /** 底层网络故障（断网、超时等 [java.io.IOException]）。 */
    class Network(cause: Throwable) : AiHotApiException("Network request failed.", cause)

    /**
     * 其它未预期的状态码。
     *
     * @property statusCode 实际收到的 HTTP 状态码，便于排查。
     */
    class Unexpected(val statusCode: Int) :
        AiHotApiException("Unexpected AI HOT API status: $statusCode.")
}

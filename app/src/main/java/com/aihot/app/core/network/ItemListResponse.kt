package com.aihot.app.core.network

import com.aihot.app.core.network.dto.ItemListDto

/**
 * `/items` 请求的结果。
 *
 * 304 Not Modified 是 `/items` 的正常缓存流程，不是错误，所以建模在异常体系之外，
 * 用来告诉调用方「内容未变，复用本地（Room）缓存即可」。
 */
sealed interface ItemListResponse {
    /**
     * 200：拿到新内容。
     *
     * @property body 解析后的条目分页数据。
     * @property etag 本次响应的 ETag，调用方应按 query 维度存下，下次带 `If-None-Match` 复用。
     */
    data class Success(
        val body: ItemListDto,
        val etag: String?,
    ) : ItemListResponse

    /** 304：内容未变，复用本地缓存。 */
    data object NotModified : ItemListResponse
}

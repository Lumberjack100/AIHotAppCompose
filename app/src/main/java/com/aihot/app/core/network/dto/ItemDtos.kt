package com.aihot.app.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `/items` 分页响应：`nextCursor` 配合 `hasNext` 决定是否继续翻页。 */
@Serializable
data class ItemListDto(
    val count: Int,
    val hasNext: Boolean,
    val nextCursor: String? = null,
    val items: List<ItemDto> = emptyList(),
)

/**
 * `/items` 的原始条目。
 *
 * `source` 在本公开 API 中**永远是字符串**，不要按旧 feed 接口的对象结构去解析。
 * `publishedAt` 保留为字符串，等 mapper 阶段再决定领域时间如何解析与归一化，
 * 让传输层维持对 API shape 的忠实表达。
 */
@Serializable
data class ItemDto(
    val id: String,
    val title: String,
    @SerialName("title_en")
    val titleEn: String? = null,
    val url: String,
    val source: String,
    val publishedAt: String? = null,
    val summary: String? = null,
    val category: String? = null,
)

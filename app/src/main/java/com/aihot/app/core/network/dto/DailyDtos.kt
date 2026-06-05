package com.aihot.app.core.network.dto

import kotlinx.serialization.Serializable

/**
 * 日报响应的原始结构。
 *
 * 时间相关字段在此一律保留为 API 原始字符串；解析成领域时间类型是 mapper 阶段的事，
 * 这样传输层始终是 API shape 的忠实表达。
 */
@Serializable
data class DailyReportDto(
    val date: String,
    val generatedAt: String,
    val windowStart: String? = null,
    val windowEnd: String? = null,
    val lead: DailyReportLeadDto? = null,
    val sections: List<DailyReportSectionDto> = emptyList(),
    val flashes: List<DailyReportFlashDto> = emptyList(),
)

/** 日报头条（lead）：当期主标题与导语，均可能缺省。 */
@Serializable
data class DailyReportLeadDto(
    val title: String? = null,
    val leadParagraph: String? = null,
)

/** 日报分节：`label` 是中文分类名（如「模型发布/更新」），下挂该分类的条目。 */
@Serializable
data class DailyReportSectionDto(
    val label: String,
    val items: List<DailyReportSectionItemDto> = emptyList(),
)

/**
 * 日报分节条目**没有远端 id**（与 `/items` 不同构）；mapper 阶段必须据此派生稳定的本地
 * `entryKey`，否则无法去重与收藏。
 */
@Serializable
data class DailyReportSectionItemDto(
    val title: String,
    val summary: String? = null,
    val sourceUrl: String? = null,
    val sourceName: String? = null,
)

/** 日报快讯（flash）：不归入分节的零散动态，带来源与发布时间。 */
@Serializable
data class DailyReportFlashDto(
    val title: String,
    val sourceName: String? = null,
    val sourceUrl: String? = null,
    val publishedAt: String? = null,
)

/** `/dailies` 索引响应：历史日报的轻量列表，供归档页浏览。 */
@Serializable
data class DailyEntriesDto(
    val count: Int,
    val items: List<DailyEntryDto> = emptyList(),
)

/** 日报索引条目。`date` 与 `generatedAt` 在网络边界保留为原始字符串。 */
@Serializable
data class DailyEntryDto(
    val date: String,
    val generatedAt: String? = null,
    val leadTitle: String? = null,
    val leadParagraph: String? = null,
)

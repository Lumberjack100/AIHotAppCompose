package com.aihot.app.core.model

import kotlinx.datetime.Instant

/**
 * UI 与收藏逻辑统一消费的 AI HOT 条目模型。
 *
 * 日报条目和精选条目的网络 shape 不同：精选有远端 id，日报没有。本模型把两者归一，
 * 上层卡片、详情页和收藏入口只需要处理稳定的 `entryKey` 与可选字段。
 */
data class AiHotEntry(
    val entryKey: String,
    val itemId: String?,
    val url: String?,
    val title: String,
    val summary: String?,
    val sourceName: String?,
    val publishedAt: Instant?,
    val category: AiHotCategory?,
    val origin: EntryOrigin,
)

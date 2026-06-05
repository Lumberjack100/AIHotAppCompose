package com.aihot.app.core.repository.mapper

import com.aihot.app.core.database.entity.DailyEntryEntity
import com.aihot.app.core.database.entity.DailyEntity
import com.aihot.app.core.database.entity.DailySectionEntity
import com.aihot.app.core.database.entity.FavoriteEntity
import com.aihot.app.core.database.entity.FeedItemEntity
import com.aihot.app.core.model.AiHotCategory
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.model.EntryOrigin
import com.aihot.app.core.network.ItemQuery
import com.aihot.app.core.network.dto.DailyReportDto
import com.aihot.app.core.network.dto.DailyReportSectionItemDto
import com.aihot.app.core.network.dto.ItemDto
import java.security.MessageDigest
import kotlinx.datetime.Instant

private const val HASH_LENGTH = 16

/**
 * 生成跨进程稳定的短摘要。
 *
 * 这里不用 `String.hashCode()`，因为它是 JVM 实现细节，不适合作为持久化 key；
 * SHA-256 摘要只依赖输入内容，适合 Room 缓存和收藏去重。
 *
 * @param value 需要生成摘要的原始字符串。
 * @param length 返回的 hex 长度，默认足够区分本地条目。
 * @return 固定长度的小写 hex 摘要。
 */
fun stableHash(value: String, length: Int = HASH_LENGTH): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
    return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
        .take(length)
}

/**
 * 为 `/items` 条目派生收藏与缓存共用的稳定 key。
 *
 * @param id 服务端返回的稳定远端 id。
 * @return `item:<id>` 形式的本地 key。
 */
fun itemEntryKey(id: String): String = "item:$id"

/**
 * 为日报条目派生稳定 key。
 *
 * 日报分节条目没有远端 id，只能用日期和条目自身稳定字段组合；优先链接，缺失时回退标题，
 * 这样同一条日报被重复解析时不会产生重复收藏。
 *
 * @param date 日报日期。
 * @param sourceUrl 条目来源链接，优先用于去重。
 * @param title 条目标题，链接缺失时作为回退输入。
 * @return `daily:<date>:<hash>` 形式的本地 key。
 */
fun dailyEntryKey(
    date: String,
    sourceUrl: String?,
    title: String,
): String {
    val identity = sourceUrl?.takeIf { it.isNotBlank() } ?: title
    return "daily:$date:${stableHash(identity)}"
}

/**
 * 把 `/items` 查询规范化为缓存桶 key。
 *
 * key 只包含 `mode + category + q + since + take`，故意不包含 cursor；cursor 表示翻页位置，
 * 不是一个新的列表语义。所有调用点都应复用此函数，避免等价 query 分裂成多个缓存桶。
 *
 * @return 稳定的 `items:<hash>` 查询 key。
 */
fun ItemQuery.toQueryKey(): String {
    val normalized = listOf(
        "mode=${mode.apiValue}",
        "category=${category.orEmpty()}",
        "q=${q?.trim().orEmpty()}",
        "since=${since.orEmpty()}",
        "take=$take",
    ).joinToString(separator = "&")
    return "items:${stableHash(normalized)}"
}

/**
 * 解析 API 返回的 ISO 时间字符串。
 *
 * 时间字段来自外部内容源，偶发脏数据不应击穿整页；解析失败统一返回 `null`，由 UI
 * 决定是否隐藏时间或显示降级文案。
 *
 * @param value API 原始时间字符串。
 * @return 解析成功的 [Instant]，失败或缺失时为 `null`。
 */
fun parseInstantOrNull(value: String?): Instant? =
    value?.let {
        runCatching { Instant.parse(it) }.getOrNull()
    }

/**
 * 把 `/items` DTO 写入精选缓存实体。
 *
 * @param queryKey 当前查询组合对应的缓存桶 key。
 * @param sortIndex 服务端返回顺序。
 * @return Room 可持久化的精选条目实体。
 */
fun ItemDto.toFeedItemEntity(
    queryKey: String,
    sortIndex: Int,
): FeedItemEntity =
    FeedItemEntity(
        queryKey = queryKey,
        itemId = id,
        entryKey = itemEntryKey(id),
        sortIndex = sortIndex,
        title = title,
        url = url,
        sourceName = source,
        publishedAt = publishedAt,
        summary = summary,
        categorySlug = category,
    )

/**
 * 把日报 DTO 拆成报头、分节和条目实体。
 *
 * @return 三类日报缓存实体，调用方在同一个事务中整体写入。
 */
fun DailyReportDto.toDailyEntities(): DailyEntities =
    DailyEntities(
        report = DailyEntity(
            date = date,
            generatedAt = generatedAt,
            windowStart = windowStart,
            windowEnd = windowEnd,
            leadTitle = lead?.title,
            leadParagraph = lead?.leadParagraph,
        ),
        sections = sections.mapIndexed { index, section ->
            DailySectionEntity(
                date = date,
                sectionIndex = index,
                label = section.label,
            )
        },
        entries = sections.flatMapIndexed { sectionIndex, section ->
            section.items.mapIndexed { entryIndex, item ->
                item.toDailyEntryEntity(
                    date = date,
                    sectionIndex = sectionIndex,
                    entryIndex = entryIndex,
                )
            }
        },
    )

/**
 * 把日报分节条目 DTO 写入 Room 实体。
 *
 * @param date 日报日期，用于稳定 key 和按期覆盖缓存。
 * @param sectionIndex 所属分节顺序。
 * @param entryIndex 分节内条目顺序。
 * @return Room 可持久化的日报条目实体。
 */
fun DailyReportSectionItemDto.toDailyEntryEntity(
    date: String,
    sectionIndex: Int,
    entryIndex: Int,
): DailyEntryEntity =
    DailyEntryEntity(
        date = date,
        sectionIndex = sectionIndex,
        entryIndex = entryIndex,
        entryKey = dailyEntryKey(
            date = date,
            sourceUrl = sourceUrl,
            title = title,
        ),
        title = title,
        summary = summary,
        sourceUrl = sourceUrl,
        sourceName = sourceName,
    )

/**
 * 把精选缓存实体转换为 UI 领域模型。
 *
 * @return 归一后的 [AiHotEntry]。
 */
fun FeedItemEntity.toAiHotEntry(): AiHotEntry =
    AiHotEntry(
        entryKey = entryKey,
        itemId = itemId,
        url = url,
        title = title,
        summary = summary,
        sourceName = sourceName,
        publishedAt = parseInstantOrNull(publishedAt),
        category = AiHotCategory.fromSlug(categorySlug),
        origin = EntryOrigin.ITEM,
    )

/**
 * 把日报缓存实体转换为 UI 领域模型。
 *
 * @return 归一后的 [AiHotEntry]。
 */
fun DailyEntryEntity.toAiHotEntry(): AiHotEntry =
    AiHotEntry(
        entryKey = entryKey,
        itemId = null,
        url = sourceUrl,
        title = title,
        summary = summary,
        sourceName = sourceName,
        publishedAt = null,
        category = null,
        origin = EntryOrigin.DAILY,
    )

/**
 * 把收藏快照恢复为 UI 领域模型。
 *
 * @return 离线可展示的 [AiHotEntry]。
 */
fun FavoriteEntity.toAiHotEntry(): AiHotEntry =
    AiHotEntry(
        entryKey = entryKey,
        itemId = itemId,
        url = url,
        title = title,
        summary = summary,
        sourceName = sourceName,
        publishedAt = parseInstantOrNull(publishedAt),
        category = AiHotCategory.fromSlug(categorySlug),
        origin = EntryOrigin.valueOf(origin),
    )

/**
 * 把 UI 领域模型保存为收藏快照。
 *
 * @param savedAt 收藏写入时间戳，调用方注入以便测试稳定。
 * @return Room 可持久化的收藏实体。
 */
fun AiHotEntry.toFavoriteEntity(savedAt: Long): FavoriteEntity =
    FavoriteEntity(
        entryKey = entryKey,
        itemId = itemId,
        url = url,
        title = title,
        summary = summary,
        sourceName = sourceName,
        publishedAt = publishedAt?.toString(),
        categorySlug = category?.apiSlug,
        origin = origin.name,
        savedAt = savedAt,
    )

/**
 * 一期日报拆分后的 Room 实体集合。
 *
 * @property report 日报报头。
 * @property sections 分节列表，按 `sectionIndex` 保序。
 * @property entries 分节条目列表，按 `sectionIndex + entryIndex` 保序。
 */
data class DailyEntities(
    val report: DailyEntity,
    val sections: List<DailySectionEntity>,
    val entries: List<DailyEntryEntity>,
)

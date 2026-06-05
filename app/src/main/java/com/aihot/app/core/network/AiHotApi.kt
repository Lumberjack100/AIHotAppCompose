package com.aihot.app.core.network

import com.aihot.app.core.network.dto.DailyEntriesDto
import com.aihot.app.core.network.dto.DailyReportDto
import kotlinx.datetime.LocalDate

/**
 * AI HOT 公开 API 契约，供 Repository 层调用。
 *
 * 本层只负责「原样搬运」API 返回的形状：DTO→领域模型映射、Room 缓存、
 * `/daily` 404 回落、Paging 编排都放到后续里程碑（P0-4 起），
 * 避免业务逻辑堆积到传输层。
 */
interface AiHotApi {
    /** 拉取最新一期日报（`/api/public/daily`）。早晨日报可能尚未生成而返回 404，回落逻辑由上层处理。 */
    suspend fun getLatestDaily(): DailyReportDto

    /**
     * 拉取指定日期的日报（`/api/public/daily/{date}`）。
     *
     * @param date 目标日期；超过最近 7 天的历史只能走此接口（`/items` 的 `since` 仅覆盖近 7 天）。
     */
    suspend fun getDaily(date: LocalDate): DailyReportDto

    /**
     * 拉取日报索引列表（`/api/public/dailies`），用于历史归档浏览。
     *
     * @param take 拉取条数上限。
     */
    suspend fun getDailies(take: Int): DailyEntriesDto

    /**
     * 读取 `/api/public/items`，可选携带 ETag 做缓存校验。
     *
     * 304 是正常的缓存命中信号，不是错误。响应体**故意不解析**——公开 API 返回 304 时
     * body 为空，若强行解析会把一次有效的缓存命中错当成反序列化失败。
     *
     * @param query 查询维度，默认精选流（见 [ItemQuery]）。
     * @param etag 上次响应按 query 维度存下的 ETag；命中则返回 [ItemListResponse.NotModified]，调用方复用本地缓存。
     */
    suspend fun getItems(
        query: ItemQuery = ItemQuery(),
        etag: String? = null,
    ): ItemListResponse
}

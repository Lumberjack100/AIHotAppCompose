package com.aihot.app.core.repository

import androidx.paging.PagingData
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.network.ItemQuery
import kotlinx.coroutines.flow.Flow

/**
 * 精选流 Repository。
 *
 * 负责按 `queryKey` 读取 ETag、处理 304 缓存命中和 200 更新缓存；后续 Paging
 * 只需要在此原子能力之上编排多页加载。
 */
interface SelectedRepository {
    /**
     * 加载一页精选数据。
     *
     * @param query `/items` 查询维度。
     * @return 条目、游标和是否来自缓存。
     */
    suspend fun loadPage(query: ItemQuery = ItemQuery()): SelectedPage

    /**
     * 以 Room-backed Pager 读取精选分页流。
     *
     * RemoteMediator 会在 [loadPage] 之上串行编排 `REFRESH` 与 `APPEND`：首页使用
     * `cursor=null`，翻页使用上一页 `nextCursor`，当 `nextCursor=null`（服务端
     * `hasNext=false`）时停止继续请求。UI 只消费 [AiHotEntry]，不直接拼接网络页或访问 DAO。
     *
     * @param query `/items` 查询维度，`cursor` 由分页编排层控制。
     * @return 可供 Paging Compose 消费的领域分页数据流。
     */
    fun pagedEntries(query: ItemQuery): Flow<PagingData<AiHotEntry>>

    /** 清除可重建缓存，保留收藏和 DataStore 偏好。 */
    suspend fun clearCache()
}

/**
 * 一页精选结果。
 *
 * @property entries 已归一为 UI 可消费模型的条目。
 * @property nextCursor 服务端下一页游标。
 * @property etag 当前 query 的 ETag。
 * @property fromCache 是否来自 304 本地缓存复用。
 */
data class SelectedPage(
    val entries: List<AiHotEntry>,
    val nextCursor: String?,
    val etag: String?,
    val fromCache: Boolean,
)

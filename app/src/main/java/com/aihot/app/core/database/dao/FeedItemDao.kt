package com.aihot.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.paging.PagingSource
import com.aihot.app.core.database.entity.FeedItemEntity

/**
 * 精选条目缓存 DAO。
 *
 * 每个 `queryKey` 是独立缓存桶，同一桶内用 `sortIndex` 保留服务端返回顺序。
 */
@Dao
abstract class FeedItemDao {
    /**
     * 覆盖写入某个查询桶的首页数据。
     *
     * @param queryKey 查询组合派生的缓存桶 key。
     * @param items 新的一页条目。
     */
    @Transaction
    open suspend fun replacePage(
        queryKey: String,
        items: List<FeedItemEntity>,
    ) {
        deleteByQueryKey(queryKey)
        insertAll(items)
    }

    /**
     * 追加写入某个查询桶的翻页数据。
     *
     * @param items 新翻页条目，调用方负责传入连续的 `sortIndex`。
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun appendPage(items: List<FeedItemEntity>)

    /**
     * 读取某个查询桶的精选条目。
     *
     * @param queryKey 查询组合派生的缓存桶 key。
     * @return 按 `sortIndex` 升序排列的条目。
     */
    @Query("SELECT * FROM feed_items WHERE queryKey = :queryKey ORDER BY sortIndex ASC")
    abstract suspend fun readItems(queryKey: String): List<FeedItemEntity>

    /**
     * 为 Paging 3 提供某个查询桶的本地数据源。
     *
     * Room 会在缓存表变更后自动让 [PagingSource] 失效并重新读取；这样列表先消费本地缓存，
     * 再由 RemoteMediator 串行补网络页，不需要 UI 自己拼接多页结果。
     *
     * @param queryKey 查询组合派生的缓存桶 key。
     * @return 按 `sortIndex` 升序读取的 Room PagingSource。
     */
    @Query("SELECT * FROM feed_items WHERE queryKey = :queryKey ORDER BY sortIndex ASC")
    abstract fun pagingSource(queryKey: String): PagingSource<Int, FeedItemEntity>

    /** 删除全部精选缓存。 */
    @Query("DELETE FROM feed_items")
    abstract suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertAll(items: List<FeedItemEntity>)

    @Query("DELETE FROM feed_items WHERE queryKey = :queryKey")
    protected abstract suspend fun deleteByQueryKey(queryKey: String)
}

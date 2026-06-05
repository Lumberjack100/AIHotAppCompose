package com.aihot.app.core.repository.impl

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.aihot.app.core.database.dao.CacheMetaDao
import com.aihot.app.core.database.dao.FeedItemDao
import com.aihot.app.core.database.entity.CacheMetaEntity
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.network.AiHotApi
import com.aihot.app.core.network.ItemListResponse
import com.aihot.app.core.network.ItemQuery
import com.aihot.app.core.repository.IoDispatcher
import com.aihot.app.core.repository.LocalCacheCleaner
import com.aihot.app.core.repository.SelectedPage
import com.aihot.app.core.repository.SelectedRepository
import com.aihot.app.core.repository.mapper.toAiHotEntry
import com.aihot.app.core.repository.mapper.toFeedItemEntity
import com.aihot.app.core.repository.mapper.toQueryKey
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * 精选 Repository 默认实现。
 *
 * 304 表示服务端内容未变，此时不能解析空 body，也不能覆盖本地缓存；直接读 Room
 * 既能复用旧内容，也能避免把有效缓存命中当成错误。
 */
class SelectedRepositoryImpl(
    private val api: AiHotApi,
    private val feedItemDao: FeedItemDao,
    private val cacheMetaDao: CacheMetaDao,
    private val cacheCleaner: LocalCacheCleaner,
    private val ioDispatcher: CoroutineDispatcher,
    private val nowMillis: () -> Long,
) : SelectedRepository {
    /**
     * Hilt 注入构造函数。
     *
     * @param api AI HOT 网络 API。
     * @param feedItemDao 精选缓存 DAO。
     * @param cacheMetaDao 缓存元数据 DAO。
     * @param cacheCleaner 清缓存事务编排。
     * @param ioDispatcher IO 调度器。
     */
    @Inject
    constructor(
        api: AiHotApi,
        feedItemDao: FeedItemDao,
        cacheMetaDao: CacheMetaDao,
        cacheCleaner: LocalCacheCleaner,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ) : this(
        api = api,
        feedItemDao = feedItemDao,
        cacheMetaDao = cacheMetaDao,
        cacheCleaner = cacheCleaner,
        ioDispatcher = ioDispatcher,
        nowMillis = { System.currentTimeMillis() },
    )

    override suspend fun loadPage(query: ItemQuery): SelectedPage =
        withContext(ioDispatcher) {
            val queryKey = query.toQueryKey()
            val meta = cacheMetaDao.get(queryKey)
            when (val response = api.getItems(query, meta?.etag)) {
                ItemListResponse.NotModified -> {
                    val cached = feedItemDao.readItems(queryKey)
                    SelectedPage(
                        entries = cached.map { it.toAiHotEntry() },
                        nextCursor = meta?.nextCursor,
                        etag = meta?.etag,
                        fromCache = true,
                    )
                }

                is ItemListResponse.Success -> {
                    val startIndex = if (query.cursor == null) {
                        0
                    } else {
                        feedItemDao.readItems(queryKey).size
                    }
                    val entities = response.body.items.mapIndexed { index, item ->
                        item.toFeedItemEntity(
                            queryKey = queryKey,
                            sortIndex = startIndex + index,
                        )
                    }
                    if (query.cursor == null) {
                        feedItemDao.replacePage(queryKey, entities)
                    } else {
                        feedItemDao.appendPage(entities)
                    }
                    cacheMetaDao.upsert(
                        CacheMetaEntity(
                            queryKey = queryKey,
                            etag = response.etag,
                            nextCursor = response.body.nextCursor,
                            updatedAt = nowMillis(),
                        ),
                    )
                    SelectedPage(
                        entries = feedItemDao.readItems(queryKey).map { it.toAiHotEntry() },
                        nextCursor = response.body.nextCursor,
                        etag = response.etag,
                        fromCache = false,
                    )
                }
            }
        }

    @OptIn(ExperimentalPagingApi::class)
    override fun pagedEntries(query: ItemQuery): Flow<PagingData<AiHotEntry>> {
        val normalizedQuery = query.copy(cursor = null)
        val queryKey = normalizedQuery.toQueryKey()
        return Pager(
            config = PagingConfig(
                pageSize = normalizedQuery.take,
                initialLoadSize = normalizedQuery.take,
                prefetchDistance = normalizedQuery.take / 2,
            ),
            remoteMediator = SelectedRemoteMediator(
                query = normalizedQuery,
                cacheMetaDao = cacheMetaDao,
                loadPage = ::loadPage,
            ),
            pagingSourceFactory = { feedItemDao.pagingSource(queryKey) },
        ).flow.map { pagingData ->
            pagingData.map { entity -> entity.toAiHotEntry() }
        }
    }

    override suspend fun clearCache() {
        withContext(ioDispatcher) {
            cacheCleaner.clearCachedData()
        }
    }
}

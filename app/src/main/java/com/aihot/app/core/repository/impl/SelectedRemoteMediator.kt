package com.aihot.app.core.repository.impl

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.aihot.app.core.database.dao.CacheMetaDao
import com.aihot.app.core.database.entity.FeedItemEntity
import com.aihot.app.core.network.ItemQuery
import com.aihot.app.core.repository.SelectedPage
import com.aihot.app.core.repository.mapper.toQueryKey

/**
 * 精选流的 Paging 远端加载编排器。
 *
 * 服务端只返回 opaque `nextCursor`，不能从最后一条本地数据推导下一页位置；因此 APPEND
 * 必须从 `CacheMeta` 读取上一次 `loadPage` 落下的游标。RemoteMediator 会串行调用 `load`，
 * 配合 Repository 里的 ETag/304 缓存语义，避免 UI 自己并发拼接分页。
 *
 * @param query 当前列表查询条件，`cursor` 会由 mediator 按加载方向重写。
 * @param cacheMetaDao 查询缓存元数据 DAO，用来读取上一页 `nextCursor`。
 * @param loadPage 既有精选分页原子能力，负责请求、304 复用与 Room 写入。
 */
@OptIn(ExperimentalPagingApi::class)
class SelectedRemoteMediator(
    private val query: ItemQuery,
    private val cacheMetaDao: CacheMetaDao,
    private val loadPage: suspend (ItemQuery) -> SelectedPage,
) : RemoteMediator<Int, FeedItemEntity>() {
    override suspend fun initialize(): InitializeAction = InitializeAction.LAUNCH_INITIAL_REFRESH

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, FeedItemEntity>,
    ): MediatorResult =
        runCatching {
            when (loadType) {
                LoadType.REFRESH -> loadPage(query.copy(cursor = null))
                LoadType.APPEND -> loadAppendPage()
                LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
            }
        }.fold(
            onSuccess = { page ->
                MediatorResult.Success(endOfPaginationReached = page.nextCursor == null)
            },
            onFailure = { error -> MediatorResult.Error(error) },
        )

    private suspend fun loadAppendPage(): SelectedPage {
        val nextCursor = cacheMetaDao.get(query.toQueryKey())?.nextCursor
            ?: return SelectedPage(
                entries = emptyList(),
                nextCursor = null,
                etag = null,
                fromCache = true,
            )
        return loadPage(query.copy(cursor = nextCursor))
    }
}

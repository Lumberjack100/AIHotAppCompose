package com.aihot.app.core.repository.impl

import com.aihot.app.core.database.dao.FavoriteDao
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.repository.FavoriteRepository
import com.aihot.app.core.repository.IoDispatcher
import com.aihot.app.core.repository.mapper.toAiHotEntry
import com.aihot.app.core.repository.mapper.toFavoriteEntity
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * 收藏 Repository 默认实现。
 *
 * 收藏写入以 `entryKey` 冲突覆盖为准，保证同一条目不会重复出现在「我的收藏」列表中。
 */
class FavoriteRepositoryImpl(
    private val favoriteDao: FavoriteDao,
    private val ioDispatcher: CoroutineDispatcher,
    private val nowMillis: () -> Long,
) : FavoriteRepository {
    /**
     * Hilt 注入构造函数。
     *
     * @param favoriteDao 收藏 DAO。
     * @param ioDispatcher IO 调度器。
     */
    @Inject
    constructor(
        favoriteDao: FavoriteDao,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ) : this(
        favoriteDao = favoriteDao,
        ioDispatcher = ioDispatcher,
        nowMillis = { System.currentTimeMillis() },
    )

    override val favorites: Flow<List<AiHotEntry>> =
        favoriteDao.observeFavorites().map { values ->
            values.map { it.toAiHotEntry() }
        }

    override suspend fun addFavorite(entry: AiHotEntry) {
        withContext(ioDispatcher) {
            favoriteDao.upsert(entry.toFavoriteEntity(savedAt = nowMillis()))
        }
    }

    override suspend fun removeFavorite(entryKey: String) {
        withContext(ioDispatcher) {
            favoriteDao.deleteByEntryKey(entryKey)
        }
    }

    override suspend fun isFavorite(entryKey: String): Boolean =
        withContext(ioDispatcher) {
            favoriteDao.get(entryKey) != null
        }
}

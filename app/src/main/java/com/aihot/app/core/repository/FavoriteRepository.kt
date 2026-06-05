package com.aihot.app.core.repository

import com.aihot.app.core.model.AiHotEntry
import kotlinx.coroutines.flow.Flow

/**
 * 收藏 Repository。
 *
 * 收藏以 `entryKey` 作为唯一键，保存离线快照；重复收藏只更新同一行。
 */
interface FavoriteRepository {
    /** 离线可读的收藏列表流。 */
    val favorites: Flow<List<AiHotEntry>>

    /**
     * 收藏一条 AI HOT 条目。
     *
     * @param entry 已归一的领域条目。
     */
    suspend fun addFavorite(entry: AiHotEntry)

    /**
     * 取消收藏。
     *
     * @param entryKey 条目稳定 key。
     */
    suspend fun removeFavorite(entryKey: String)

    /**
     * 查询条目是否已收藏。
     *
     * @param entryKey 条目稳定 key。
     * @return 已收藏返回 `true`。
     */
    suspend fun isFavorite(entryKey: String): Boolean
}

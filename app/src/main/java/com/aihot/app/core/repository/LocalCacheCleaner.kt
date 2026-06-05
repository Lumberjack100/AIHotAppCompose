package com.aihot.app.core.repository

import com.aihot.app.core.database.AiHotDatabase
import javax.inject.Inject

/**
 * 本地缓存清理编排。
 *
 * Repository 通过这个小接口触发数据库事务，测试可替换为 fake；真实实现仍复用
 * [AiHotDatabase.clearCachedData]，确保清缓存不误删收藏。
 */
interface LocalCacheCleaner {
    /** 清除日报、精选和缓存元数据，保留收藏。 */
    suspend fun clearCachedData()
}

/**
 * 基于 Room 事务的缓存清理实现。
 *
 * @property database AI HOT Room 数据库。
 */
class RoomLocalCacheCleaner @Inject constructor(
    private val database: AiHotDatabase,
) : LocalCacheCleaner {
    override suspend fun clearCachedData() {
        database.clearCachedData()
    }
}

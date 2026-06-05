package com.aihot.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.aihot.app.core.database.dao.CacheMetaDao
import com.aihot.app.core.database.dao.DailyDao
import com.aihot.app.core.database.dao.FavoriteDao
import com.aihot.app.core.database.dao.FeedItemDao
import com.aihot.app.core.database.entity.CacheMetaEntity
import com.aihot.app.core.database.entity.DailyEntryEntity
import com.aihot.app.core.database.entity.DailyEntity
import com.aihot.app.core.database.entity.DailySectionEntity
import com.aihot.app.core.database.entity.FavoriteEntity
import com.aihot.app.core.database.entity.FeedItemEntity

/**
 * AI HOT 本地数据库。
 *
 * P0 首版没有历史 schema，因此这里不配置迁移；收藏也在同一个库里，后续首次改 schema
 * 时必须补正式迁移，不能用 destructive migration 误删用户收藏。
 */
@Database(
    entities = [
        DailyEntity::class,
        DailySectionEntity::class,
        DailyEntryEntity::class,
        FeedItemEntity::class,
        FavoriteEntity::class,
        CacheMetaEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AiHotDatabase : RoomDatabase() {
    /** 获取日报缓存 DAO。 */
    abstract fun dailyDao(): DailyDao

    /** 获取精选缓存 DAO。 */
    abstract fun feedItemDao(): FeedItemDao

    /** 获取收藏 DAO。 */
    abstract fun favoriteDao(): FavoriteDao

    /** 获取缓存元数据 DAO。 */
    abstract fun cacheMetaDao(): CacheMetaDao

    /**
     * 清除可重建缓存，但保留收藏。
     *
     * 日报、精选和 ETag 都能重新从公开 API 拉取；收藏是用户主动保存的数据，不能被清缓存误删。
     */
    suspend fun clearCachedData() {
        withTransaction {
            dailyDao().deleteAllDaily()
            feedItemDao().deleteAll()
            cacheMetaDao().deleteAll()
        }
    }
}

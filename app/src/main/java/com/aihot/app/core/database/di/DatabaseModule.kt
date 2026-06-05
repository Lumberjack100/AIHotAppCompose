package com.aihot.app.core.database.di

import android.content.Context
import androidx.room.Room
import com.aihot.app.core.database.AiHotDatabase
import com.aihot.app.core.database.dao.CacheMetaDao
import com.aihot.app.core.database.dao.DailyDao
import com.aihot.app.core.database.dao.FavoriteDao
import com.aihot.app.core.database.dao.FeedItemDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Room 数据库依赖注入模块。
 *
 * 注意：`FavoriteEntity` 与缓存表在同一个库中，未来改 schema 时必须写迁移，
 * 不能为了省事启用 destructive migration，否则会误删用户收藏。
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    /**
     * 提供全局单例数据库。
     *
     * @param context 应用级 Context。
     * @return AI HOT Room 数据库。
     */
    @Provides
    @Singleton
    fun provideAiHotDatabase(
        @ApplicationContext context: Context,
    ): AiHotDatabase =
        Room.databaseBuilder(
            context,
            AiHotDatabase::class.java,
            "aihot.db",
        ).build()

    /** 提供日报缓存 DAO。 */
    @Provides
    fun provideDailyDao(database: AiHotDatabase): DailyDao = database.dailyDao()

    /** 提供精选缓存 DAO。 */
    @Provides
    fun provideFeedItemDao(database: AiHotDatabase): FeedItemDao = database.feedItemDao()

    /** 提供收藏 DAO。 */
    @Provides
    fun provideFavoriteDao(database: AiHotDatabase): FavoriteDao = database.favoriteDao()

    /** 提供缓存元数据 DAO。 */
    @Provides
    fun provideCacheMetaDao(database: AiHotDatabase): CacheMetaDao = database.cacheMetaDao()
}

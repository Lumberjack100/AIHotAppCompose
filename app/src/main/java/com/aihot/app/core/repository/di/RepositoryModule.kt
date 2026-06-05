package com.aihot.app.core.repository.di

import com.aihot.app.core.repository.DailyRepository
import com.aihot.app.core.repository.FavoriteRepository
import com.aihot.app.core.repository.LocalCacheCleaner
import com.aihot.app.core.repository.RoomLocalCacheCleaner
import com.aihot.app.core.repository.SelectedRepository
import com.aihot.app.core.repository.SettingsRepository
import com.aihot.app.core.repository.impl.DailyRepositoryImpl
import com.aihot.app.core.repository.impl.FavoriteRepositoryImpl
import com.aihot.app.core.repository.impl.SelectedRepositoryImpl
import com.aihot.app.core.repository.impl.SettingsRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Repository 绑定模块。
 *
 * 接口与实现分离，后续 ViewModel 只依赖接口；单测可替换 fake 实现或 fake DAO。
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    /** 绑定日报 Repository。 */
    @Binds
    @Singleton
    abstract fun bindDailyRepository(impl: DailyRepositoryImpl): DailyRepository

    /** 绑定精选 Repository。 */
    @Binds
    @Singleton
    abstract fun bindSelectedRepository(impl: SelectedRepositoryImpl): SelectedRepository

    /** 绑定收藏 Repository。 */
    @Binds
    @Singleton
    abstract fun bindFavoriteRepository(impl: FavoriteRepositoryImpl): FavoriteRepository

    /** 绑定设置 Repository。 */
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    /** 绑定本地缓存清理编排。 */
    @Binds
    @Singleton
    abstract fun bindLocalCacheCleaner(impl: RoomLocalCacheCleaner): LocalCacheCleaner
}

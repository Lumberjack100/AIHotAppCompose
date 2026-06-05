package com.aihot.app.core.datastore.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val SETTINGS_FILE_NAME = "aihot_settings"

/**
 * DataStore 依赖注入模块。
 *
 * 偏好文件名固定，方便后续迁移和排查；所有设置通过 Repository 访问，不让 UI 直接读写 key。
 */
@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {
    /**
     * 提供全局单例 Preferences DataStore。
     *
     * @param context 应用级 Context。
     * @return 用户偏好 DataStore。
     */
    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile(SETTINGS_FILE_NAME)
        }
}

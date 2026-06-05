package com.aihot.app.core.repository.impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.aihot.app.core.datastore.AiHotPreferenceKeys
import com.aihot.app.core.datastore.decodeStringList
import com.aihot.app.core.datastore.encodeStringList
import com.aihot.app.core.repository.IoDispatcher
import com.aihot.app.core.repository.SettingsRepository
import com.aihot.app.core.repository.UserPreferences
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val SEARCH_HISTORY_LIMIT = 10

/**
 * 基于 Preferences DataStore 的设置 Repository 实现。
 *
 * 所有写入都通过 DataStore `edit {}` 事务完成；搜索历史的去重、置顶与裁剪在同一个事务内
 * 读改写，避免并发写入时丢失更新。
 */
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SettingsRepository {
    override val preferences: Flow<UserPreferences> =
        dataStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { preferences ->
                UserPreferences(
                    appearance = preferences[AiHotPreferenceKeys.APPEARANCE]
                        ?: AiHotPreferenceKeys.DEFAULT_APPEARANCE,
                    fontScale = preferences[AiHotPreferenceKeys.FONT_SCALE]
                        ?: AiHotPreferenceKeys.DEFAULT_FONT_SCALE,
                    dailyNotificationEnabled = preferences[AiHotPreferenceKeys.DAILY_NOTIFICATION_ENABLED]
                        ?: AiHotPreferenceKeys.DEFAULT_DAILY_NOTIFICATION_ENABLED,
                    dailyNotificationHour = preferences[AiHotPreferenceKeys.DAILY_NOTIFICATION_HOUR]
                        ?: AiHotPreferenceKeys.DEFAULT_DAILY_NOTIFICATION_HOUR,
                    followKeywords = decodeStringList(preferences[AiHotPreferenceKeys.FOLLOW_KEYWORDS]),
                    searchHistory = decodeStringList(preferences[AiHotPreferenceKeys.SEARCH_HISTORY]),
                )
            }

    override suspend fun setAppearance(appearance: String) {
        dataStoreEdit {
            it[AiHotPreferenceKeys.APPEARANCE] = appearance
        }
    }

    override suspend fun setFontScale(fontScale: Int) {
        dataStoreEdit {
            it[AiHotPreferenceKeys.FONT_SCALE] = fontScale
        }
    }

    override suspend fun setDailyNotificationEnabled(enabled: Boolean) {
        dataStoreEdit {
            it[AiHotPreferenceKeys.DAILY_NOTIFICATION_ENABLED] = enabled
        }
    }

    override suspend fun setDailyNotificationHour(hour: Int) {
        dataStoreEdit {
            it[AiHotPreferenceKeys.DAILY_NOTIFICATION_HOUR] = hour
        }
    }

    override suspend fun setFollowKeywords(keywords: List<String>) {
        dataStoreEdit {
            it[AiHotPreferenceKeys.FOLLOW_KEYWORDS] = encodeStringList(keywords)
        }
    }

    override suspend fun addSearchHistory(keyword: String) {
        val normalized = keyword.trim()
        if (normalized.isEmpty()) return

        dataStoreEdit { preferences ->
            val current = decodeStringList(preferences[AiHotPreferenceKeys.SEARCH_HISTORY])
            val next = listOf(normalized)
                .plus(current.filterNot { it == normalized })
                .take(SEARCH_HISTORY_LIMIT)
            preferences[AiHotPreferenceKeys.SEARCH_HISTORY] = encodeStringList(next)
        }
    }

    override suspend fun clearSearchHistory() {
        dataStoreEdit {
            it[AiHotPreferenceKeys.SEARCH_HISTORY] = encodeStringList(emptyList())
        }
    }

    private suspend fun dataStoreEdit(
        transform: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit,
    ) {
        withContext(ioDispatcher) {
            dataStore.edit(transform)
        }
    }
}

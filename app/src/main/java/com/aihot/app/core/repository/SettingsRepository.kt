package com.aihot.app.core.repository

import kotlinx.coroutines.flow.Flow

/**
 * 用户设置 Repository。
 *
 * 负责把 DataStore 的 key/value 与 JSON 编码细节收口，对上层只暴露稳定的偏好流和写入方法。
 */
interface SettingsRepository {
    /** 用户偏好快照流；未写入字段会补默认值。 */
    val preferences: Flow<UserPreferences>

    /**
     * 设置外观模式。
     *
     * @param appearance `system`、`light` 或 `dark`。
     */
    suspend fun setAppearance(appearance: String)

    /**
     * 设置字体缩放百分比。
     *
     * @param fontScale 允许值由 UI 控制，通常为 90/100/112/125。
     */
    suspend fun setFontScale(fontScale: Int)

    /**
     * 设置日报通知开关。
     *
     * @param enabled 是否开启每日通知。
     */
    suspend fun setDailyNotificationEnabled(enabled: Boolean)

    /**
     * 设置日报通知小时。
     *
     * @param hour 24 小时制小时值。
     */
    suspend fun setDailyNotificationHour(hour: Int)

    /**
     * 覆盖订阅词列表。
     *
     * @param keywords 保序的订阅关键词列表。
     */
    suspend fun setFollowKeywords(keywords: List<String>)

    /**
     * 写入一条搜索历史。
     *
     * 重复词会被移动到最前，列表最多保留 10 条。
     *
     * @param keyword 搜索关键词；空白值会被忽略。
     */
    suspend fun addSearchHistory(keyword: String)

    /** 清空搜索历史，不影响其它偏好。 */
    suspend fun clearSearchHistory()
}

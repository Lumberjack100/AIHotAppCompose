package com.aihot.app.core.repository

import com.aihot.app.core.datastore.AiHotPreferenceKeys

/**
 * 设置页与业务层消费的用户偏好快照。
 *
 * DataStore 内部按基础类型保存；Repository 对外统一成这个稳定模型，让 UI 不直接依赖
 * key 名称或 JSON 编码细节。
 */
data class UserPreferences(
    val appearance: String,
    val fontScale: Int,
    val dailyNotificationEnabled: Boolean,
    val dailyNotificationHour: Int,
    val followKeywords: List<String>,
    val searchHistory: List<String>,
) {
    /** 用户偏好默认值集合。 */
    companion object {
        /** 未写入任何偏好时的明确默认值。 */
        val DEFAULT = UserPreferences(
            appearance = AiHotPreferenceKeys.DEFAULT_APPEARANCE,
            fontScale = AiHotPreferenceKeys.DEFAULT_FONT_SCALE,
            dailyNotificationEnabled = AiHotPreferenceKeys.DEFAULT_DAILY_NOTIFICATION_ENABLED,
            dailyNotificationHour = AiHotPreferenceKeys.DEFAULT_DAILY_NOTIFICATION_HOUR,
            followKeywords = emptyList(),
            searchHistory = emptyList(),
        )
    }
}

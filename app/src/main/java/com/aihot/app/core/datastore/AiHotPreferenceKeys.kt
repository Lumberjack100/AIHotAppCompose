package com.aihot.app.core.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * AI HOT 用户偏好的 DataStore key 与默认值。
 *
 * 这里集中管理 key 名称，避免 Repository、设置页和测试各自拼字符串导致迁移困难。
 */
object AiHotPreferenceKeys {
    /** 外观跟随系统的默认值。 */
    const val DEFAULT_APPEARANCE = "system"

    /** 字体缩放默认百分比。 */
    const val DEFAULT_FONT_SCALE = 100

    /** 日报通知默认关闭，避免未授权时打扰用户。 */
    const val DEFAULT_DAILY_NOTIFICATION_ENABLED = false

    /** 日报通知默认小时，后续通知能力接入时复用。 */
    const val DEFAULT_DAILY_NOTIFICATION_HOUR = 8

    /** 外观模式 key，取值为 `system`、`light` 或 `dark`。 */
    val APPEARANCE = stringPreferencesKey("appearance")

    /** 字体缩放百分比 key。 */
    val FONT_SCALE = intPreferencesKey("font_scale")

    /** 日报通知开关 key。 */
    val DAILY_NOTIFICATION_ENABLED = booleanPreferencesKey("daily_notification_enabled")

    /** 日报通知小时 key。 */
    val DAILY_NOTIFICATION_HOUR = intPreferencesKey("daily_notification_hour")

    /** 订阅词 JSON 列表 key。 */
    val FOLLOW_KEYWORDS = stringPreferencesKey("follow_keywords")

    /** 搜索历史 JSON 列表 key。 */
    val SEARCH_HISTORY = stringPreferencesKey("search_history")
}

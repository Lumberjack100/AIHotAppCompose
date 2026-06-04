package com.aihot.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * AI HOT 的全局品牌主题。
 *
 * 品牌主色来自原型 `tokens.jsx` 的天蓝种子色 `#0EA5E9`。这里不启用
 * Material You 动态取色，是为了避免系统壁纸色覆盖品牌色，导致不同设备上的
 * 导航、卡片和状态组件视觉不一致。`Typography` 全部使用 `sp`，因此会自动跟随
 * Android 系统字体缩放；调用方只需要包裹内容，不需要额外处理字号倍率。
 *
 * @param darkTheme 是否使用深色品牌色板，默认跟随系统深浅色。
 * @param content 被主题包裹的 Compose 内容。
 */
@Composable
fun AiHotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        AiHotDarkColorScheme
    } else {
        AiHotLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AiHotTypography,
        content = content,
    )
}

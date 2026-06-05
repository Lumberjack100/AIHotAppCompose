package com.aihot.app.feature.daily

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 日报昨日回落提示。
 *
 * `/daily` 404 常见于早晨日报尚未生成，此时 Repository 会回落到昨日内容；
 * 横幅把这个数据决策明确告诉用户，避免误以为已经看到今天的日报。
 *
 * @param fallbackDate 实际展示的昨日日报日期。
 * @param modifier 外层修饰符。
 */
@Composable
fun FallbackBanner(
    fallbackDate: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = "今日日报尚未生成，当前展示的是昨日日报（$fallbackDate）",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

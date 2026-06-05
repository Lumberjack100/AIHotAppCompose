package com.aihot.app.feature.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * 日报加载骨架。
 *
 * P0 只需要稳定占位，不做 shimmer 动画，避免引入额外依赖和持续重组。
 *
 * @param contentPadding 与真实列表一致的内容边距。
 * @param modifier 外层修饰符。
 */
@Composable
fun SkeletonDigest(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily-skeleton")
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PlaceholderBlock(
            modifier = Modifier
                .fillMaxWidth(0.42f)
                .height(20.dp),
        )
        repeat(3) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PlaceholderBlock(
                    modifier = Modifier
                        .fillMaxWidth(0.32f)
                        .height(22.dp),
                )
                repeat(2) {
                    PlaceholderBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(88.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderBlock(
    modifier: Modifier,
) {
    Box(
        modifier = modifier.background(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
        ),
    )
}

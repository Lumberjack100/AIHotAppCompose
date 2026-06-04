package com.aihot.app.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * 页面级加载、空内容与错误状态。
 *
 * 该组件集中处理各 Tab 都会遇到的三态，页面只需要传入状态和刷新/重试回调。
 * Loading 不暴露取消入口；Empty 走 `onRefresh`；Error 走 `onRetry`，便于后续
 * Repository 或 ViewModel 保持单向数据流。
 */
sealed interface AiHotViewState {
    data object Loading : AiHotViewState

    data class Empty(
        val title: String,
        val message: String,
    ) : AiHotViewState

    data class Error(
        val title: String,
        val message: String,
    ) : AiHotViewState
}

/**
 * 渲染 [AiHotViewState]。
 *
 * @param state 当前页面状态。
 * @param onRefresh 空状态刷新回调。
 * @param onRetry 错误状态重试回调。
 * @param modifier 外层修饰符。
 */
@Composable
fun AiHotStateView(
    state: AiHotViewState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (state) {
            AiHotViewState.Loading -> {
                CircularProgressIndicator()
                Text(
                    text = "正在加载",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is AiHotViewState.Empty -> {
                StateCopy(title = state.title, message = state.message)
                TextButton(onClick = onRefresh) {
                    Text("刷新")
                }
            }

            is AiHotViewState.Error -> {
                StateCopy(title = state.title, message = state.message)
                Button(onClick = onRetry) {
                    Text("重试")
                }
            }
        }
    }
}

@Composable
private fun StateCopy(
    title: String,
    message: String,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Preview(name = "State view light")
@Composable
private fun AiHotStateViewLightPreview() {
    AiHotTheme(darkTheme = false) {
        AiHotStateView(
            state = AiHotViewState.Empty(
                title = "暂无内容",
                message = "稍后刷新看看新的 AI 热点。",
            ),
            onRefresh = {},
            onRetry = {},
        )
    }
}

@Preview(name = "State view dark")
@Composable
private fun AiHotStateViewDarkPreview() {
    AiHotTheme(darkTheme = true) {
        AiHotStateView(
            state = AiHotViewState.Error(
                title = "加载失败",
                message = "网络状态不稳定，请重试。",
            ),
            onRefresh = {},
            onRetry = {},
        )
    }
}

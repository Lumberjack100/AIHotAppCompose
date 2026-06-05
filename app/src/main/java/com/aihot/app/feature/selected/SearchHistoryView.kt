package com.aihot.app.feature.selected

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 搜索模式下的历史搜索区域。
 *
 * 少于 2 个字符时页面不建 Paging 查询，转而展示这里的历史词，让用户能快速回填旧搜索。
 *
 * @param history 历史搜索词，已由偏好层去重置顶。
 * @param onPickHistory 点击某个历史词。
 * @param onClearHistory 清空历史搜索。
 * @param modifier 外层修饰符。
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SearchHistoryView(
    history: List<String>,
    onPickHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "历史搜索",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            if (history.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Text("清除")
                }
            }
        }
        if (history.isEmpty()) {
            Text(
                text = "暂无历史搜索",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                history.forEach { keyword ->
                    AssistChip(
                        onClick = { onPickHistory(keyword) },
                        label = { Text(keyword) },
                    )
                }
            }
        }
    }
}

package com.aihot.app.feature.selected

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.aihot.app.core.designsystem.AiHotNewsCard
import com.aihot.app.core.designsystem.AiHotStateView
import com.aihot.app.core.designsystem.AiHotViewState
import com.aihot.app.core.model.AiHotEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * 精选 Paging 列表内容。
 *
 * 页面传入 Paging 流后，这里统一把 `LoadState` 映射成首屏加载、空、错误以及底部翻页状态；
 * 条目卡片只消费 [AiHotEntry]，点击时把稳定 `entryKey` 上抛。
 *
 * @param pagingItems 当前筛选条件对应的 Paging 数据流。
 * @param isSearching 是否为搜索结果列表，用于切换空态文案。
 * @param onOpenDetail 条目点击回调。
 * @param modifier 外层修饰符。
 */
@Composable
fun SelectedListContent(
    pagingItems: Flow<PagingData<AiHotEntry>>,
    isSearching: Boolean,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = pagingItems.collectAsLazyPagingItems()
    SelectedListContent(
        items = items,
        isSearching = isSearching,
        onOpenDetail = onOpenDetail,
        modifier = modifier,
    )
}

@Composable
private fun SelectedListContent(
    items: LazyPagingItems<AiHotEntry>,
    isSearching: Boolean,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val refresh = items.loadState.refresh
    when {
        refresh is LoadState.Loading && items.itemCount == 0 -> AiHotStateView(
            state = AiHotViewState.Loading,
            onRefresh = items::refresh,
            onRetry = items::retry,
            modifier = modifier.fillMaxSize(),
        )

        refresh is LoadState.Error && items.itemCount == 0 -> AiHotStateView(
            state = AiHotViewState.Error(
                title = "加载失败",
                message = refresh.error.message ?: "网络状态不稳定，请稍后重试。",
            ),
            onRefresh = items::refresh,
            onRetry = items::retry,
            modifier = modifier.fillMaxSize(),
        )

        refresh is LoadState.NotLoading && items.itemCount == 0 -> AiHotStateView(
            state = AiHotViewState.Empty(
                title = if (isSearching) "未找到相关资讯" else "暂无内容",
                message = if (isSearching) {
                    "换个关键词试试。"
                } else {
                    "稍后刷新看看新的 AI 热点。"
                },
            ),
            onRefresh = items::refresh,
            onRetry = items::retry,
            modifier = modifier.fillMaxSize(),
        )

        else -> LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("selected-list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                count = items.itemCount,
                key = items.itemKey { it.entryKey },
            ) { index ->
                val entry = items[index] ?: return@items
                SelectedEntryCard(
                    entry = entry,
                    onClick = { onOpenDetail(entry.entryKey) },
                )
            }
            item(key = "selected-footer") {
                SelectedListFooter(
                    appendState = items.loadState.append,
                    onRetry = items::retry,
                )
            }
        }
    }
}

@Composable
private fun SelectedEntryCard(
    entry: AiHotEntry,
    onClick: () -> Unit,
) {
    AiHotNewsCard(
        title = entry.title,
        summary = entry.summary.orEmpty(),
        source = entry.sourceName.orEmpty(),
        time = entry.publishedAt?.toSelectedTime().orEmpty(),
        category = SelectedCategory.labelOf(entry.category),
        onClick = onClick,
    )
}

@Composable
private fun SelectedListFooter(
    appendState: LoadState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (appendState) {
            is LoadState.Loading -> Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(
                    text = "正在加载更多",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is LoadState.Error -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "加载失败",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onRetry,
                    modifier = Modifier.testTag("selected-append-retry"),
                ) {
                    Text("重试")
                }
            }

            is LoadState.NotLoading -> Unit
        }
    }
}

private fun kotlinx.datetime.Instant.toSelectedTime(): String {
    val dateTime = toLocalDateTime(TimeZone.currentSystemDefault())
    return "%02d-%02d %02d:%02d".format(
        dateTime.monthNumber,
        dateTime.dayOfMonth,
        dateTime.hour,
        dateTime.minute,
    )
}

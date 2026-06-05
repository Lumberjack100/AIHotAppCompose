package com.aihot.app.feature.daily

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aihot.app.R
import com.aihot.app.core.designsystem.AiHotStateView
import com.aihot.app.core.designsystem.AiHotTopAppBar
import com.aihot.app.core.designsystem.AiHotViewState
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * 绑定 ViewModel 的日报页面入口。
 *
 * 该入口负责用生命周期感知方式收集 `StateFlow`，再把纯状态交给无状态页面渲染。
 *
 * @param viewModel 日报页 ViewModel。
 * @param onOpenDetail 条目详情导航回调。
 * @param onOpenArchive 日报归档导航回调。
 * @param modifier 外层修饰符。
 */
@Composable
fun DailyScreen(
    viewModel: DailyViewModel,
    onOpenDetail: (String) -> Unit,
    onOpenArchive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DailyScreen(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::refresh,
        onOpenDetail = onOpenDetail,
        onOpenArchive = onOpenArchive,
        modifier = modifier,
    )
}

/**
 * 日报页面的无状态渲染入口。
 *
 * 页面只按 [DailyUiState] 分发 UI，不持有 `NavController`，方便单测和 Compose UI Test
 * 直接覆盖 Loading/Content/Fallback/Empty/Error 五态。
 *
 * @param uiState 当前 UI 状态。
 * @param onRefresh 空态刷新或内容态下拉刷新回调。
 * @param onRetry 错误态重试回调。
 * @param onOpenDetail 条目详情导航回调。
 * @param onOpenArchive 日报归档导航回调。
 * @param modifier 外层修饰符。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyScreen(
    uiState: DailyUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenArchive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshMessage = uiState.snackbarMessage

    LaunchedEffect(refreshMessage?.id) {
        if (refreshMessage != null) {
            snackbarHostState.showSnackbar(refreshMessage.text)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            AiHotTopAppBar(
                title = "日报",
                actions = {
                    IconButton(onClick = onOpenArchive) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = stringResource(R.string.action_open_archive),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        when (uiState) {
            DailyUiState.Loading -> SkeletonDigest(contentPadding = contentPadding)
            is DailyUiState.Content -> DailyContent(
                report = uiState.report,
                isRefreshing = uiState.isRefreshing,
                contentPadding = contentPadding,
                onRefresh = onRefresh,
                onOpenDetail = onOpenDetail,
            )
            is DailyUiState.Fallback -> DailyContent(
                report = uiState.report,
                fallbackDate = uiState.fallbackDate,
                isRefreshing = uiState.isRefreshing,
                contentPadding = contentPadding,
                onRefresh = onRefresh,
                onOpenDetail = onOpenDetail,
            )
            is DailyUiState.Empty -> AiHotStateView(
                state = AiHotViewState.Empty(
                    title = uiState.title,
                    message = uiState.message,
                ),
                onRefresh = onRefresh,
                onRetry = onRetry,
                modifier = Modifier.padding(contentPadding),
            )
            is DailyUiState.Error -> AiHotStateView(
                state = AiHotViewState.Error(
                    title = uiState.title,
                    message = uiState.message,
                ),
                onRefresh = onRefresh,
                onRetry = onRetry,
                modifier = Modifier.padding(contentPadding),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyContent(
    report: DailyUiReport,
    isRefreshing: Boolean,
    contentPadding: PaddingValues,
    onRefresh: () -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    fallbackDate: String? = null,
) {
    val pullToRefreshState = rememberPullToRefreshState()
    val latestRefreshing by rememberUpdatedState(isRefreshing)

    LaunchedEffect(pullToRefreshState) {
        snapshotFlow { pullToRefreshState.isRefreshing }
            .distinctUntilChanged()
            .collect { pulled ->
                if (pulled && !latestRefreshing) {
                    onRefresh()
                }
            }
    }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            pullToRefreshState.startRefresh()
        } else {
            pullToRefreshState.endRefresh()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .nestedScroll(pullToRefreshState.nestedScrollConnection),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("daily-list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            item {
                Text(
                    text = "日报日期 ${report.date}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            if (fallbackDate != null) {
                item {
                    FallbackBanner(
                        fallbackDate = fallbackDate,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }
            items(
                items = report.sections,
                key = { it.label },
            ) { section ->
                DailySectionCard(
                    section = section,
                    onEntryClick = onOpenDetail,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
        PullToRefreshContainer(
            state = pullToRefreshState,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

private val DailyUiState.snackbarMessage: DailyRefreshMessage?
    get() = when (this) {
        is DailyUiState.Content -> this.refreshMessage
        is DailyUiState.Fallback -> this.refreshMessage
        DailyUiState.Loading,
        is DailyUiState.Empty,
        is DailyUiState.Error,
        -> null
    }

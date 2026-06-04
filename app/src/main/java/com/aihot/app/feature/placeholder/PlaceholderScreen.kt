package com.aihot.app.feature.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aihot.app.core.designsystem.AiHotTopAppBar

@Composable
fun DailyPlaceholderScreen(
    onOpenDetail: () -> Unit,
    onOpenArchive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoutePlaceholderScreen(
        title = "日报",
        message = "日报列表与昨日回落状态将在后续里程碑接入真实数据。",
        modifier = modifier,
    ) {
        Button(onClick = onOpenDetail) {
            Text("查看详情占位")
        }
        OutlinedButton(onClick = onOpenArchive) {
            Text("查看归档")
        }
    }
}

@Composable
fun SelectedPlaceholderScreen(
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoutePlaceholderScreen(
        title = "精选",
        message = "精选列表、搜索与筛选会复用本次新增的卡片和状态组件。",
        modifier = modifier,
    ) {
        Button(onClick = onOpenDetail) {
            Text("查看精选详情")
        }
    }
}

@Composable
fun FollowPlaceholderScreen(
    modifier: Modifier = Modifier,
) {
    RoutePlaceholderScreen(
        title = "关注",
        message = "本地订阅词和关注流将在后续 DataStore 与数据层里程碑实现。",
        modifier = modifier,
    )
}

@Composable
fun MinePlaceholderScreen(
    onOpenFavorites: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenArchive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoutePlaceholderScreen(
        title = "我的",
        message = "收藏、缓存、字号和关于页入口先打通导航可达性。",
        modifier = modifier,
    ) {
        Button(onClick = onOpenFavorites) {
            Text("查看收藏")
        }
        OutlinedButton(onClick = onOpenAbout) {
            Text("关于 AI HOT")
        }
        OutlinedButton(onClick = onOpenArchive) {
            Text("查看归档")
        }
    }
}

@Composable
fun DetailPlaceholderScreen(
    entryKey: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoutePlaceholderScreen(
        title = "详情",
        message = "entryKey: $entryKey",
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@Composable
fun ArchivePlaceholderScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoutePlaceholderScreen(
        title = "归档",
        message = "日历归档入口已接入，真实月份数据留待后续里程碑。",
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@Composable
fun FavoritesPlaceholderScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoutePlaceholderScreen(
        title = "收藏",
        message = "收藏列表先保留本地可达入口，数据层接入后复用同一路由。",
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@Composable
fun AboutPlaceholderScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoutePlaceholderScreen(
        title = "关于",
        message = "AI HOT 是匿名只读的中文 AI 资讯客户端。",
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@Composable
private fun RoutePlaceholderScreen(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    actions: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        AiHotTopAppBar(
            title = title,
            onNavigateBack = onNavigateBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(PaddingValues(horizontal = 24.dp, vertical = 32.dp)),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Column(
                modifier = Modifier.padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = actions,
            )
        }
    }
}

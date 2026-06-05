package com.aihot.app.feature.daily

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aihot.app.core.designsystem.AiHotNewsCard
import com.aihot.app.core.model.AiHotEntry

/**
 * 日报版块卡片。
 *
 * 外层卡片只负责聚合标题和条目列表，单条资讯仍复用设计系统的 [AiHotNewsCard]；
 * 点击条目时只上抛稳定 `entryKey`，导航由页面外层处理。
 *
 * @param section 已按页面顺序整理的日报版块。
 * @param onEntryClick 条目点击回调，参数为稳定 `entryKey`。
 * @param modifier 外层修饰符。
 */
@Composable
fun DailySectionCard(
    section: DailyUiSection,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = section.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            section.entries.forEach { entry ->
                DailyEntryCard(
                    entry = entry,
                    sectionLabel = section.label,
                    onClick = { onEntryClick(entry.entryKey) },
                )
            }
        }
    }
}

@Composable
private fun DailyEntryCard(
    entry: AiHotEntry,
    sectionLabel: String,
    onClick: () -> Unit,
) {
    AiHotNewsCard(
        title = entry.title,
        summary = entry.summary.orEmpty(),
        source = entry.sourceName?.takeIf { it.isNotBlank() } ?: "AI HOT",
        time = "日报",
        category = sectionLabel,
        onClick = onClick,
    )
}

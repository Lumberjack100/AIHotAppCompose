package com.aihot.app.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * 资讯条目卡片。
 *
 * 卡片只接收标题、摘要、来源、时间和分类等展示参数，不依赖 `core/model`。
 * 这样 P0-2 可以先沉淀可复用视觉组件，后续真实领域模型落地时再由页面层完成映射。
 *
 * @param title 资讯标题。
 * @param summary 资讯摘要，可为空。
 * @param source 来源名称。
 * @param time 发布时间或日报内展示时间文案。
 * @param category 分类文案。
 * @param onClick 点击卡片时触发。
 * @param modifier 外层修饰符。
 */
@Composable
fun AiHotNewsCard(
    title: String,
    summary: String,
    source: String,
    time: String,
    category: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = source,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Preview(name = "News card light")
@Composable
private fun AiHotNewsCardLightPreview() {
    AiHotTheme(darkTheme = false) {
        AiHotNewsCard(
            title = "OpenAI 发布新的多模态模型能力",
            summary = "新模型强化了长上下文、多轮推理与实时语音体验，适合移动端资讯摘要展示。",
            source = "AI HOT",
            time = "10:24",
            category = "模型",
            onClick = {},
        )
    }
}

@Preview(name = "News card dark")
@Composable
private fun AiHotNewsCardDarkPreview() {
    AiHotTheme(darkTheme = true) {
        AiHotNewsCard(
            title = "OpenAI 发布新的多模态模型能力",
            summary = "新模型强化了长上下文、多轮推理与实时语音体验，适合移动端资讯摘要展示。",
            source = "AI HOT",
            time = "10:24",
            category = "模型",
            onClick = {},
        )
    }
}

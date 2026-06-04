package com.aihot.app.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * AI HOT 通用底部弹层。
 *
 * 弹层显隐由调用方控制：`visible = true` 时挂载 Material 3
 * `ModalBottomSheet`，关闭、下滑或点击遮罩后通过 `onDismissRequest` 通知调用方收起。
 *
 * @param visible 是否显示弹层。
 * @param onDismissRequest 关闭请求回调。
 * @param modifier 外层修饰符。
 * @param content 弹层内容。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiHotBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (visible) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            content = { content() },
        )
    }
}

@Preview(name = "Bottom sheet light")
@Composable
private fun AiHotBottomSheetLightPreview() {
    AiHotTheme(darkTheme = false) {
        AiHotBottomSheet(visible = true, onDismissRequest = {}) {
            BottomSheetPreviewContent()
        }
    }
}

@Preview(name = "Bottom sheet dark")
@Composable
private fun AiHotBottomSheetDarkPreview() {
    AiHotTheme(darkTheme = true) {
        AiHotBottomSheet(visible = true, onDismissRequest = {}) {
            BottomSheetPreviewContent()
        }
    }
}

@Composable
private fun BottomSheetPreviewContent() {
    Column(modifier = Modifier.padding(24.dp)) {
        Text(
            text = "关注关键词",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "后续里程碑会在这里管理本地订阅词。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

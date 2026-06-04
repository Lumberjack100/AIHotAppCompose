package com.aihot.app.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

/**
 * AI HOT 筛选 Chip。
 *
 * Chip 完全受控：选中态由调用方传入，点击后通过 `onSelectedChange`
 * 把下一态交回调用方，避免组件内部持有筛选状态。
 *
 * @param label 显示文案。
 * @param selected 是否选中。
 * @param onSelectedChange 点击后回调新的选中态。
 * @param modifier 外层修饰符。
 */
@Composable
fun AiHotFilterChip(
    label: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = { onSelectedChange(!selected) },
        label = { Text(label) },
        modifier = modifier,
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                )
            }
        } else {
            null
        },
    )
}

@Preview(name = "Filter chip light")
@Composable
private fun AiHotFilterChipLightPreview() {
    AiHotTheme(darkTheme = false) {
        AiHotFilterChip(label = "模型", selected = true, onSelectedChange = {})
    }
}

@Preview(name = "Filter chip dark")
@Composable
private fun AiHotFilterChipDarkPreview() {
    AiHotTheme(darkTheme = true) {
        AiHotFilterChip(label = "工具", selected = true, onSelectedChange = {})
    }
}

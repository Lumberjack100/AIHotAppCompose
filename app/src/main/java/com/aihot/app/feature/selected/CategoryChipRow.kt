package com.aihot.app.feature.selected

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aihot.app.core.designsystem.AiHotFilterChip
import com.aihot.app.core.model.AiHotCategory

/**
 * 精选页分类筛选 chip 行。
 *
 * 组件完全受控，点击后只把目标分类上抛；是否重建 query key 由 ViewModel 决定。
 *
 * @param selectedCategory 当前选中的分类，`null` 表示全部。
 * @param onCategorySelected 分类点击回调。
 * @param modifier 外层修饰符。
 */
@Composable
fun CategoryChipRow(
    selectedCategory: AiHotCategory?,
    onCategorySelected: (AiHotCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        SelectedCategory.all.forEach { item ->
            AiHotFilterChip(
                label = item.label,
                selected = item.category == selectedCategory,
                onSelectedChange = { onCategorySelected(item.category) },
            )
        }
    }
}

package com.aihot.app.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.aihot.app.R

/**
 * AI HOT 页面顶栏。
 *
 * 顶栏保持无状态：标题、返回行为和右侧动作都由调用方传入。只有在
 * `onNavigateBack` 非空时才显示返回入口，避免根页面出现无效返回按钮。
 *
 * @param title 顶栏标题。
 * @param modifier 外层修饰符。
 * @param onNavigateBack 可选返回回调，非空时展示返回按钮。
 * @param actions 可选右侧动作槽。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiHotTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = { Text(title) },
        modifier = modifier,
        navigationIcon = {
            if (onNavigateBack != null) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            }
        },
        actions = { actions() },
    )
}

@Preview(name = "Top app bar light")
@Composable
private fun AiHotTopAppBarLightPreview() {
    AiHotTheme(darkTheme = false) {
        AiHotTopAppBar(title = "日报", onNavigateBack = {})
    }
}

@Preview(name = "Top app bar dark")
@Composable
private fun AiHotTopAppBarDarkPreview() {
    AiHotTheme(darkTheme = true) {
        AiHotTopAppBar(title = "日报", onNavigateBack = {})
    }
}

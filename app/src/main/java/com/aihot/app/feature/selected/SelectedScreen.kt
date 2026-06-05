package com.aihot.app.feature.selected

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.PagingData
import com.aihot.app.R
import com.aihot.app.core.designsystem.AiHotTopAppBar
import com.aihot.app.core.model.AiHotCategory
import com.aihot.app.core.model.AiHotEntry
import kotlinx.coroutines.flow.Flow

/**
 * 绑定 ViewModel 的精选页入口。
 *
 * 这里只做生命周期感知收集与事件转发，页面渲染仍交给无状态重载，便于 UI Test 覆盖。
 *
 * @param viewModel 精选页 ViewModel。
 * @param onOpenDetail 条目详情导航回调。
 * @param modifier 外层修饰符。
 */
@Composable
fun SelectedScreen(
    viewModel: SelectedViewModel,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val queryInput by viewModel.queryInput.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    SelectedScreen(
        filter = filter,
        queryInput = queryInput,
        searchHistory = searchHistory,
        pagingItems = viewModel.pagingItems,
        onCategorySelected = viewModel::selectCategory,
        onEnterSearch = viewModel::enterSearch,
        onExitSearch = viewModel::exitSearch,
        onQueryInputChange = viewModel::onQueryInputChange,
        onSubmitSearch = viewModel::submitSearch,
        onPickHistory = viewModel::pickHistory,
        onClearHistory = viewModel::clearHistory,
        onOpenDetail = onOpenDetail,
        modifier = modifier,
    )
}

/**
 * 精选页无状态渲染入口。
 *
 * 浏览态展示搜索框、分类 chip 和分页列表；搜索态在短词时展示历史搜索，提交词不少于 2
 * 个字符后展示 Paging 搜索结果。页面不持有 `NavController`，只上抛条目点击事件。
 *
 * @param filter 当前筛选状态。
 * @param queryInput 搜索输入框草稿。
 * @param searchHistory 历史搜索词。
 * @param pagingItems 当前筛选对应的 Paging 数据流。
 * @param onCategorySelected 分类点击回调。
 * @param onEnterSearch 进入搜索模式回调。
 * @param onExitSearch 退出搜索模式回调。
 * @param onQueryInputChange 输入框文本变化回调。
 * @param onSubmitSearch 搜索提交回调。
 * @param onPickHistory 历史词点击回调。
 * @param onClearHistory 清空历史回调。
 * @param onOpenDetail 条目点击回调。
 * @param modifier 外层修饰符。
 */
@Composable
fun SelectedScreen(
    filter: SelectedFilter,
    queryInput: String,
    searchHistory: List<String>,
    pagingItems: Flow<PagingData<AiHotEntry>>,
    onCategorySelected: (AiHotCategory?) -> Unit,
    onEnterSearch: () -> Unit,
    onExitSearch: () -> Unit,
    onQueryInputChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onPickHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (filter.isSearching) {
        SelectedSearchScreen(
            filter = filter,
            queryInput = queryInput,
            searchHistory = searchHistory,
            pagingItems = pagingItems,
            onExitSearch = onExitSearch,
            onQueryInputChange = onQueryInputChange,
            onSubmitSearch = onSubmitSearch,
            onPickHistory = onPickHistory,
            onClearHistory = onClearHistory,
            onOpenDetail = onOpenDetail,
            modifier = modifier,
        )
    } else {
        SelectedBrowseScreen(
            filter = filter,
            pagingItems = pagingItems,
            onCategorySelected = onCategorySelected,
            onEnterSearch = onEnterSearch,
            onOpenDetail = onOpenDetail,
            modifier = modifier,
        )
    }
}

@Composable
private fun SelectedBrowseScreen(
    filter: SelectedFilter,
    pagingItems: Flow<PagingData<AiHotEntry>>,
    onCategorySelected: (AiHotCategory?) -> Unit,
    onEnterSearch: () -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AiHotTopAppBar(title = "精选") },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            SelectedSearchField(
                onClick = onEnterSearch,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            CategoryChipRow(
                selectedCategory = filter.category,
                onCategorySelected = onCategorySelected,
            )
            SelectedListContent(
                pagingItems = pagingItems,
                isSearching = false,
                onOpenDetail = onOpenDetail,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SelectedSearchScreen(
    filter: SelectedFilter,
    queryInput: String,
    searchHistory: List<String>,
    pagingItems: Flow<PagingData<AiHotEntry>>,
    onExitSearch: () -> Unit,
    onQueryInputChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onPickHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        SearchAppBar(
            queryInput = queryInput,
            onQueryInputChange = onQueryInputChange,
            onSubmitSearch = onSubmitSearch,
            onExitSearch = onExitSearch,
        )
        if (filter.hasCommittedSearch()) {
            SelectedListContent(
                pagingItems = pagingItems,
                isSearching = true,
                onOpenDetail = onOpenDetail,
                modifier = Modifier.weight(1f),
            )
        } else {
            SearchHistoryView(
                history = searchHistory,
                onPickHistory = onPickHistory,
                onClearHistory = onClearHistory,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SelectedSearchField(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("selected-search-field"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "搜索标题 / 摘要",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun SearchAppBar(
    queryInput: String,
    onQueryInputChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onExitSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        IconButton(onClick = onExitSearch) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        TextField(
            value = queryInput,
            onValueChange = onQueryInputChange,
            singleLine = true,
            placeholder = { Text("搜索标题 / 摘要") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (queryInput.isNotEmpty()) {
                    IconButton(onClick = { onQueryInputChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "清空搜索",
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
            modifier = Modifier
                .weight(1f)
                .testTag("selected-search-input"),
        )
    }
}

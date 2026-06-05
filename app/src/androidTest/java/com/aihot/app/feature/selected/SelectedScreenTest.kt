package com.aihot.app.feature.selected

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.aihot.app.core.designsystem.AiHotTheme
import com.aihot.app.core.model.AiHotCategory
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.model.EntryOrigin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SelectedScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun browseModeShowsCategoryChipsAndList() {
        setSelectedContent()

        composeRule.onNodeWithText("全部").assertIsDisplayed()
        composeRule.onNodeWithText("模型").assertIsDisplayed()
        composeRule.onNodeWithText("精选标题").assertIsDisplayed()
    }

    @Test
    fun clickingSearchFieldShowsHistory() {
        composeRule.setContent {
            var filter by remember { mutableStateOf(SelectedFilter()) }
            AiHotTheme(darkTheme = false) {
                SelectedScreen(
                    filter = filter,
                    queryInput = "",
                    searchHistory = listOf("OpenAI"),
                    pagingItems = pagingDataFlow(),
                    onCategorySelected = { filter = filter.copy(category = it) },
                    onEnterSearch = { filter = filter.copy(isSearching = true, committedQuery = "") },
                    onExitSearch = { filter = filter.copy(isSearching = false, committedQuery = "") },
                    onQueryInputChange = {},
                    onSubmitSearch = {},
                    onPickHistory = {},
                    onClearHistory = {},
                    onOpenDetail = {},
                )
            }
        }

        composeRule.onNodeWithTag("selected-search-field").performClick()

        composeRule.onNodeWithText("历史搜索").assertIsDisplayed()
        composeRule.onNodeWithText("OpenAI").assertIsDisplayed()
    }

    @Test
    fun emptySearchResultShowsEmptyState() {
        setSelectedContent(
            filter = SelectedFilter(isSearching = true, committedQuery = "missing"),
            pagingItems = flowOf(PagingData.from(emptyList())),
        )

        composeRule.onNodeWithText("未找到相关资讯").assertIsDisplayed()
    }

    @Test
    fun appendFailureShowsFooterRetry() {
        setSelectedContent(
            pagingItems = Pager(PagingConfig(pageSize = 1, initialLoadSize = 1)) {
                AppendErrorPagingSource()
            }.flow,
        )

        composeRule.onNodeWithTag("selected-list").performScrollToNode(hasText("加载失败"))
        composeRule.onNodeWithTag("selected-append-retry").assertIsDisplayed()
    }

    @Test
    fun clickingEntrySendsEntryKey() {
        var openedEntryKey = ""
        setSelectedContent(onOpenDetail = { openedEntryKey = it })

        composeRule.onNodeWithText("精选标题").performClick()

        assertEquals("item:selected", openedEntryKey)
    }

    private fun setSelectedContent(
        filter: SelectedFilter = SelectedFilter(),
        queryInput: String = "",
        searchHistory: List<String> = emptyList(),
        pagingItems: Flow<PagingData<AiHotEntry>> = pagingDataFlow(),
        onOpenDetail: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            AiHotTheme(darkTheme = false) {
                SelectedScreen(
                    filter = filter,
                    queryInput = queryInput,
                    searchHistory = searchHistory,
                    pagingItems = pagingItems,
                    onCategorySelected = {},
                    onEnterSearch = {},
                    onExitSearch = {},
                    onQueryInputChange = {},
                    onSubmitSearch = {},
                    onPickHistory = {},
                    onClearHistory = {},
                    onOpenDetail = onOpenDetail,
                )
            }
        }
    }

    private class AppendErrorPagingSource : PagingSource<Int, AiHotEntry>() {
        override fun getRefreshKey(state: PagingState<Int, AiHotEntry>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, AiHotEntry> =
            if (params.key == null) {
                LoadResult.Page(
                    data = listOf(entry("append-first")),
                    prevKey = null,
                    nextKey = 1,
                )
            } else {
                LoadResult.Error(IllegalStateException("append failed"))
            }
    }
}

private fun pagingDataFlow(): Flow<PagingData<AiHotEntry>> =
    flowOf(PagingData.from(listOf(entry("selected"))))

private fun entry(id: String): AiHotEntry =
    AiHotEntry(
        entryKey = "item:$id",
        itemId = id,
        url = "https://example.com/$id",
        title = if (id == "selected") "精选标题" else "翻页标题",
        summary = "摘要",
        sourceName = "Example",
        publishedAt = null,
        category = AiHotCategory.AI_MODELS,
        origin = EntryOrigin.ITEM,
    )

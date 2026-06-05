package com.aihot.app.feature.selected

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.aihot.app.core.model.AiHotCategory
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.repository.SelectedRepository
import com.aihot.app.core.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 精选页状态机。
 *
 * ViewModel 只保存分类、搜索模式和输入框草稿；真正的分页、缓存和 ETag/304 仍由
 * Repository 负责。筛选状态一变化就重建 query key 对应的 Pager，旧流由 `flatMapLatest`
 * 自动取消。
 */
@HiltViewModel
class SelectedViewModel @Inject constructor(
    private val selectedRepository: SelectedRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _filter = MutableStateFlow(SelectedFilter())
    private val _queryInput = MutableStateFlow("")

    /** 当前分类与搜索模式状态。 */
    val filter: StateFlow<SelectedFilter> = _filter.asStateFlow()

    /** 搜索输入框草稿文本；改动它不会直接发起网络请求。 */
    val queryInput: StateFlow<String> = _queryInput.asStateFlow()

    /** 用户偏好中的搜索历史。 */
    val searchHistory: StateFlow<List<String>> = settingsRepository.preferences
        .map { it.searchHistory }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    /** 当前筛选条件对应的 Paging 数据流。 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val pagingItems: Flow<PagingData<AiHotEntry>> = filter
        .flatMapLatest { selectedFilter ->
            buildQueryOrNull(selectedFilter)
                ?.let(selectedRepository::pagedEntries)
                ?: flowOf(PagingData.empty())
        }
        .cachedIn(viewModelScope)

    /**
     * 切换浏览分类。
     *
     * @param category 目标分类；`null` 表示全部。
     */
    fun selectCategory(category: AiHotCategory?) {
        _filter.value = SelectedFilter(category = category)
        _queryInput.value = ""
    }

    /** 进入搜索模式并展示历史搜索。 */
    fun enterSearch() {
        _filter.value = _filter.value.copy(isSearching = true, committedQuery = "")
        _queryInput.value = ""
    }

    /** 退出搜索模式，回到当前浏览分类。 */
    fun exitSearch() {
        _filter.value = SelectedFilter(category = _filter.value.category)
        _queryInput.value = ""
    }

    /**
     * 更新搜索输入框草稿。
     *
     * @param text 用户当前输入内容。
     */
    fun onQueryInputChange(text: String) {
        _queryInput.value = text
        if (text.trim().length < MIN_SEARCH_LENGTH_FOR_VIEW_MODEL && _filter.value.isSearching) {
            _filter.value = _filter.value.copy(committedQuery = "")
        }
    }

    /** 提交当前输入框内容，满足 2 字符门槛时才触发搜索并写入历史。 */
    fun submitSearch() {
        val keyword = _queryInput.value.trim()
        if (keyword.length < MIN_SEARCH_LENGTH_FOR_VIEW_MODEL) {
            _filter.value = _filter.value.copy(isSearching = true, committedQuery = "")
            return
        }
        _filter.value = _filter.value.copy(isSearching = true, committedQuery = keyword)
        viewModelScope.launch {
            settingsRepository.addSearchHistory(keyword)
        }
    }

    /**
     * 选择历史搜索词。
     *
     * @param keyword 历史搜索关键词。
     */
    fun pickHistory(keyword: String) {
        _queryInput.value = keyword
        submitSearch()
    }

    /** 清空历史搜索。 */
    fun clearHistory() {
        viewModelScope.launch {
            settingsRepository.clearSearchHistory()
        }
    }
}

private const val MIN_SEARCH_LENGTH_FOR_VIEW_MODEL = 2

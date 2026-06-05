package com.aihot.app.feature.daily

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aihot.app.core.repository.DailyRepository
import com.aihot.app.core.repository.DailyResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * 日报页状态机。
 *
 * ViewModel 只协调缓存优先回显与刷新结果映射；`/daily` 404 昨日回落、缓存写入和
 * 网络错误分类仍由 Repository 负责，避免 UI 层直接理解接口细节。
 */
@HiltViewModel
class DailyViewModel @Inject constructor(
    private val repository: DailyRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<DailyUiState>(DailyUiState.Loading)
    private var messageId = 0L

    /** 日报页可观察的单一 UI 状态。 */
    val uiState: StateFlow<DailyUiState> = _uiState.asStateFlow()

    init {
        loadCachedThenRefresh()
    }

    /**
     * 重新请求日报。
     *
     * 空态、错误态按钮和内容态下拉刷新都复用这个入口；内容态刷新失败时保留旧内容。
     */
    fun refresh() {
        val current = _uiState.value
        _uiState.value = current.withRefreshing()
        viewModelScope.launch {
            applyResult(repository.getDaily(today()), keepContentOnFailure = current.hasContent)
        }
    }

    private fun loadCachedThenRefresh() {
        viewModelScope.launch {
            val cached = repository.getCachedDaily(today())
            if (cached != null) {
                _uiState.value = cached.toUiState(isRefreshing = true)
            } else {
                _uiState.value = DailyUiState.Loading
            }
            applyResult(repository.getDaily(today()), keepContentOnFailure = cached != null)
        }
    }

    private fun DailyUiState.withRefreshing(): DailyUiState =
        when (this) {
            is DailyUiState.Content -> copy(isRefreshing = true, refreshMessage = null)
            is DailyUiState.Fallback -> copy(isRefreshing = true, refreshMessage = null)
            DailyUiState.Loading,
            is DailyUiState.Empty,
            is DailyUiState.Error,
            -> DailyUiState.Loading
        }

    private fun applyResult(
        result: DailyResult,
        keepContentOnFailure: Boolean,
    ) {
        _uiState.value = when (result) {
            is DailyResult.Success -> result.toUiState(isRefreshing = false)
            is DailyResult.Unavailable -> {
                val current = _uiState.value
                if (keepContentOnFailure && current.hasContent) {
                    current.withRefreshMessage("刷新失败，已保留当前日报")
                } else {
                    DailyUiState.Error(
                        title = "加载失败",
                        message = "网络状态不稳定，请稍后重试。",
                    )
                }
            }
        }
    }

    private fun DailyResult.Success.toUiState(isRefreshing: Boolean): DailyUiState {
        val report = DailyUiReport(
            date = date,
            sections = sections.toOrderedDailyUiSections(),
        )
        if (report.sections.isEmpty()) {
            return DailyUiState.Empty(
                title = "暂无日报",
                message = "今日暂时没有可展示的 AI 热点，稍后刷新看看。",
            )
        }
        return if (fallbackToYesterday) {
            DailyUiState.Fallback(
                report = report,
                fallbackDate = date,
                isRefreshing = isRefreshing,
            )
        } else {
            DailyUiState.Content(
                report = report,
                isRefreshing = isRefreshing,
            )
        }
    }

    private fun DailyUiState.withRefreshMessage(text: String): DailyUiState =
        when (this) {
            is DailyUiState.Content -> copy(
                isRefreshing = false,
                refreshMessage = DailyRefreshMessage(id = nextMessageId(), text = text),
            )
            is DailyUiState.Fallback -> copy(
                isRefreshing = false,
                refreshMessage = DailyRefreshMessage(id = nextMessageId(), text = text),
            )
            DailyUiState.Loading,
            is DailyUiState.Empty,
            is DailyUiState.Error,
            -> this
        }

    private fun nextMessageId(): Long {
        messageId += 1
        return messageId
    }

    private val DailyUiState.hasContent: Boolean
        get() = this is DailyUiState.Content || this is DailyUiState.Fallback

    private fun today(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
}

package com.aihot.app.feature.daily

import com.aihot.app.core.model.AiHotEntry

/**
 * 日报页的互斥 UI 状态。
 *
 * 页面只消费这个状态和事件回调，不直接访问 Repository；刷新失败这类非阻塞提示
 * 会挂在内容态里，让旧内容继续可见。
 */
sealed interface DailyUiState {
    /** 首屏没有缓存可回显时的加载状态。 */
    data object Loading : DailyUiState

    /**
     * 正常展示当日日报。
     *
     * @property report 已整理为页面展示顺序的日报内容。
     * @property isRefreshing 下拉刷新或重试是否仍在进行。
     * @property refreshMessage 刷新失败等一次性提示；为空时不展示 Snackbar。
     */
    data class Content(
        val report: DailyUiReport,
        val isRefreshing: Boolean = false,
        val refreshMessage: DailyRefreshMessage? = null,
    ) : DailyUiState

    /**
     * 当日日报尚未生成时展示昨日内容。
     *
     * @property report 已整理为页面展示顺序的日报内容。
     * @property fallbackDate 实际回落到的日报日期。
     * @property isRefreshing 下拉刷新或重试是否仍在进行。
     * @property refreshMessage 刷新失败等一次性提示；为空时不展示 Snackbar。
     */
    data class Fallback(
        val report: DailyUiReport,
        val fallbackDate: String,
        val isRefreshing: Boolean = false,
        val refreshMessage: DailyRefreshMessage? = null,
    ) : DailyUiState

    /**
     * 当日没有可展示条目的空状态。
     *
     * @property title 空状态标题。
     * @property message 空状态说明。
     */
    data class Empty(
        val title: String,
        val message: String,
    ) : DailyUiState

    /**
     * 没有缓存且请求失败的整页错误状态。
     *
     * @property title 错误状态标题。
     * @property message 错误状态说明。
     */
    data class Error(
        val title: String,
        val message: String,
    ) : DailyUiState
}

/**
 * 日报页面可直接渲染的内容模型。
 *
 * @property date 实际展示的日报日期。
 * @property sections 已按产品固定顺序排列的非空版块。
 */
data class DailyUiReport(
    val date: String,
    val sections: List<DailyUiSection>,
)

/**
 * 日报页面版块。
 *
 * @property label 页面展示的版块标题。
 * @property entries 版块内保序条目。
 */
data class DailyUiSection(
    val label: String,
    val entries: List<AiHotEntry>,
)

/**
 * 内容态里的非阻塞刷新提示。
 *
 * @property id 单调递增 id，避免相同文案被 Compose 当成同一次事件。
 * @property text 展示给用户的简短提示。
 */
data class DailyRefreshMessage(
    val id: Long,
    val text: String,
)

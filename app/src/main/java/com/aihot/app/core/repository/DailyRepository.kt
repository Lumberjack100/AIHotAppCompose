package com.aihot.app.core.repository

import com.aihot.app.core.model.AiHotEntry
import kotlinx.datetime.LocalDate

/**
 * 日报数据 Repository。
 *
 * 负责把 `/daily` 的网络结果写入缓存，并在当期日报尚未生成时执行昨日回落；
 * 上层只消费结果态，不直接处理 HTTP 404。
 */
interface DailyRepository {
    /**
     * 读取本地可回显的日报缓存。
     *
     * @param today 当前日期，用参数传入便于测试和时区控制。
     * @return 今日缓存；若今日缺失但昨日存在，则返回带回落标记的昨日缓存；都缺失时返回 `null`。
     */
    suspend fun getCachedDaily(today: LocalDate): DailyResult.Success?

    /**
     * 获取日报数据。
     *
     * @param today 当前日期，用参数传入便于测试和时区控制。
     * @return 成功日报或明确不可用态。
     */
    suspend fun getDaily(today: LocalDate): DailyResult

    /** 清除可重建缓存，保留收藏和 DataStore 偏好。 */
    suspend fun clearCache()
}

/**
 * 日报分节领域模型。
 *
 * @property label API 返回的分节标题，UI 会按固定产品顺序重新排列已知标题。
 * @property entries 分节内保序条目。
 */
data class DailySection(
    val label: String,
    val entries: List<AiHotEntry>,
)

/**
 * 日报加载结果。
 *
 * 404 回落昨日是正常数据决策，使用 [Success.fallbackToYesterday] 告知 UI 显示提示；
 * 当当日和昨日均不可得时返回 [Unavailable]，不伪造空日报。
 */
sealed interface DailyResult {
    /**
     * 成功得到一期日报。
     *
     * @property date 实际展示的日报日期。
     * @property entries 已归一为 UI 可消费模型的日报条目。
     * @property fallbackToYesterday 是否因当期未生成而回落昨日。
     * @property sections 保留日报原始分节顺序的条目集合。
     */
    data class Success(
        val date: String,
        val entries: List<AiHotEntry>,
        val fallbackToYesterday: Boolean,
        val sections: List<DailySection> = listOf(DailySection(label = "日报", entries = entries)),
    ) : DailyResult

    /**
     * 当日和昨日均不可得。
     *
     * @property error 最后一次失败原因，便于 ViewModel 映射错误态。
     */
    data class Unavailable(val error: Throwable?) : DailyResult
}

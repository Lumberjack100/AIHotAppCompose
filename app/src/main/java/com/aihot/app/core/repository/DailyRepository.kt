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
     */
    data class Success(
        val date: String,
        val entries: List<AiHotEntry>,
        val fallbackToYesterday: Boolean,
    ) : DailyResult

    /**
     * 当日和昨日均不可得。
     *
     * @property error 最后一次失败原因，便于 ViewModel 映射错误态。
     */
    data class Unavailable(val error: Throwable?) : DailyResult
}

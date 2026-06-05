package com.aihot.app.core.repository.impl

import com.aihot.app.core.database.dao.DailyCache
import com.aihot.app.core.database.dao.DailyDao
import com.aihot.app.core.network.AiHotApi
import com.aihot.app.core.network.AiHotApiException
import com.aihot.app.core.repository.DailyRepository
import com.aihot.app.core.repository.DailyResult
import com.aihot.app.core.repository.DailySection
import com.aihot.app.core.repository.IoDispatcher
import com.aihot.app.core.repository.LocalCacheCleaner
import com.aihot.app.core.repository.mapper.toAiHotEntry
import com.aihot.app.core.repository.mapper.toDailyEntities
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * 日报 Repository 默认实现。
 *
 * `/daily` 的 404 表示当期可能尚未生成，不是普通空列表；这里先查昨日缓存，再按需请求
 * 昨日日报，并用 `fallbackToYesterday` 把数据决策传给上层。
 */
class DailyRepositoryImpl @Inject constructor(
    private val api: AiHotApi,
    private val dailyDao: DailyDao,
    private val cacheCleaner: LocalCacheCleaner,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DailyRepository {
    override suspend fun getCachedDaily(today: LocalDate): DailyResult.Success? =
        withContext(ioDispatcher) {
            val todayValue = today.toString()
            dailyDao.readDaily(todayValue)?.toSuccess(fallbackToYesterday = false)
                ?: dailyDao.readDaily(today.minus(DatePeriod(days = 1)).toString())
                    ?.toSuccess(fallbackToYesterday = true)
        }

    override suspend fun getDaily(today: LocalDate): DailyResult =
        withContext(ioDispatcher) {
            try {
                val dto = api.getLatestDaily()
                val entities = dto.toDailyEntities()
                dailyDao.replaceDaily(entities.report, entities.sections, entities.entries)
                dailyDao.readDaily(entities.report.date)
                    ?.toSuccess(fallbackToYesterday = false)
                    ?: DailyResult.Success(
                        date = entities.report.date,
                        entries = emptyList(),
                        fallbackToYesterday = false,
                        sections = emptyList(),
                    )
            } catch (error: AiHotApiException.NotFound) {
                loadYesterday(today, error)
            } catch (error: Throwable) {
                DailyResult.Unavailable(error)
            }
        }

    override suspend fun clearCache() {
        withContext(ioDispatcher) {
            cacheCleaner.clearCachedData()
        }
    }

    private suspend fun loadYesterday(
        today: LocalDate,
        originalError: Throwable,
    ): DailyResult {
        val yesterday = today.minus(DatePeriod(days = 1)).toString()
        val cached = dailyDao.readDaily(yesterday)
        if (cached != null) {
            return cached.toSuccess(fallbackToYesterday = true)
        }

        return try {
            val dto = api.getDaily(LocalDate.parse(yesterday))
            val entities = dto.toDailyEntities()
            dailyDao.replaceDaily(entities.report, entities.sections, entities.entries)
            dailyDao.readDaily(entities.report.date)
                ?.toSuccess(fallbackToYesterday = true)
                ?: DailyResult.Success(
                    date = entities.report.date,
                    entries = emptyList(),
                    fallbackToYesterday = true,
                    sections = emptyList(),
                )
        } catch (error: Throwable) {
            DailyResult.Unavailable(error.takeUnless { it == originalError } ?: originalError)
        }
    }

    private fun DailyCache.toSuccess(fallbackToYesterday: Boolean): DailyResult.Success {
        val dailySections = sections.map { section ->
            DailySection(
                label = section.section.label,
                entries = section.entries.map { it.toAiHotEntry() },
            )
        }
        return DailyResult.Success(
            date = report.date,
            entries = dailySections.flatMap { it.entries },
            fallbackToYesterday = fallbackToYesterday,
            sections = dailySections,
        )
    }
}

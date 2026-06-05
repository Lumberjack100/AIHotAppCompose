package com.aihot.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aihot.app.core.database.entity.DailyEntryEntity
import com.aihot.app.core.database.entity.DailyEntity
import com.aihot.app.core.database.entity.DailySectionEntity

/**
 * 日报缓存 DAO。
 *
 * 写入同一日期时按「整期日报」覆盖，避免上一次缓存残留旧分节或旧条目。
 */
@Dao
abstract class DailyDao {
    /**
     * 用一组报头、分节和条目覆盖指定日期的日报缓存。
     *
     * @param report 日报报头，日期来自 `report.date`。
     * @param sections 该期日报的全部分节。
     * @param entries 该期日报的全部分节条目。
     */
    @Transaction
    open suspend fun replaceDaily(
        report: DailyEntity,
        sections: List<DailySectionEntity>,
        entries: List<DailyEntryEntity>,
    ) {
        deleteDaily(report.date)
        insertReport(report)
        insertSections(sections)
        insertEntries(entries)
    }

    /**
     * 按日期完整读回一期日报。
     *
     * @param date 日报日期。
     * @return 命中时返回报头和按 `sectionIndex` 保序的分节；未命中返回 `null`。
     */
    @Transaction
    open suspend fun readDaily(date: String): DailyCache? {
        val report = getReport(date) ?: return null
        val sections = getSections(date).map { section ->
            DailySectionCache(
                section = section,
                entries = getEntries(date, section.sectionIndex),
            )
        }
        return DailyCache(report = report, sections = sections)
    }

    /** 删除所有日报缓存，供「清除缓存」事务调用。 */
    @Transaction
    open suspend fun deleteAllDaily() {
        deleteAllEntries()
        deleteAllSections()
        deleteAllReports()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertReport(report: DailyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertSections(sections: List<DailySectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertEntries(entries: List<DailyEntryEntity>)

    @Query("SELECT * FROM daily_reports WHERE date = :date")
    protected abstract suspend fun getReport(date: String): DailyEntity?

    @Query("SELECT * FROM daily_sections WHERE date = :date ORDER BY sectionIndex ASC")
    protected abstract suspend fun getSections(date: String): List<DailySectionEntity>

    @Query(
        "SELECT * FROM daily_entries " +
            "WHERE date = :date AND sectionIndex = :sectionIndex " +
            "ORDER BY entryIndex ASC",
    )
    protected abstract suspend fun getEntries(
        date: String,
        sectionIndex: Int,
    ): List<DailyEntryEntity>

    @Query("DELETE FROM daily_entries WHERE date = :date")
    protected abstract suspend fun deleteEntries(date: String)

    @Query("DELETE FROM daily_sections WHERE date = :date")
    protected abstract suspend fun deleteSections(date: String)

    @Query("DELETE FROM daily_reports WHERE date = :date")
    protected abstract suspend fun deleteReport(date: String)

    @Transaction
    protected open suspend fun deleteDaily(date: String) {
        deleteEntries(date)
        deleteSections(date)
        deleteReport(date)
    }

    @Query("DELETE FROM daily_entries")
    protected abstract suspend fun deleteAllEntries()

    @Query("DELETE FROM daily_sections")
    protected abstract suspend fun deleteAllSections()

    @Query("DELETE FROM daily_reports")
    protected abstract suspend fun deleteAllReports()
}

/**
 * 一期日报的完整缓存结构。
 *
 * @property report 日报报头。
 * @property sections 按 `sectionIndex` 排列的分节与条目。
 */
data class DailyCache(
    val report: DailyEntity,
    val sections: List<DailySectionCache>,
)

/**
 * 单个日报分节及其条目。
 *
 * @property section 分节元数据。
 * @property entries 分节内按 `entryIndex` 排列的条目。
 */
data class DailySectionCache(
    val section: DailySectionEntity,
    val entries: List<DailyEntryEntity>,
)

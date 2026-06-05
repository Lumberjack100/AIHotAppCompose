package com.aihot.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 日报报头缓存。
 *
 * 以日期作为一期日报的唯一键，保留 API 原始时间字符串；领域时间解析放在 mapper，
 * 让本地缓存忠实记录服务端返回内容。
 */
@Entity(tableName = "daily_reports")
data class DailyEntity(
    @PrimaryKey val date: String,
    val generatedAt: String,
    val windowStart: String?,
    val windowEnd: String?,
    val leadTitle: String?,
    val leadParagraph: String?,
)

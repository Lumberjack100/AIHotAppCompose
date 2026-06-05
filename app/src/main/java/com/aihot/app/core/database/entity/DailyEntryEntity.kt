package com.aihot.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * 日报分节条目缓存。
 *
 * 日报条目没有远端 id，所以写库前必须派生稳定 `entryKey`；收藏去重和离线详情都依赖
 * 这个 key 在多次解析之间保持不变。
 */
@Entity(
    tableName = "daily_entries",
    primaryKeys = ["date", "sectionIndex", "entryIndex"],
    indices = [Index("date"), Index("entryKey")],
)
data class DailyEntryEntity(
    val date: String,
    val sectionIndex: Int,
    val entryIndex: Int,
    val entryKey: String,
    val title: String,
    val summary: String?,
    val sourceUrl: String?,
    val sourceName: String?,
)

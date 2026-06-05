package com.aihot.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * 日报分节缓存。
 *
 * `sectionIndex` 保留服务端分节顺序，读回时不能按标题或分类重排，否则日报 5 个版块
 * 的产品叙事会被破坏。
 */
@Entity(
    tableName = "daily_sections",
    primaryKeys = ["date", "sectionIndex"],
    indices = [Index("date")],
)
data class DailySectionEntity(
    val date: String,
    val sectionIndex: Int,
    val label: String,
)

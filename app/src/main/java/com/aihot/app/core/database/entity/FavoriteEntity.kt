package com.aihot.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 收藏条目的离线快照。
 *
 * `entryKey` 是唯一键，用于防止同一条目重复收藏；标题、摘要、来源和链接会随收藏一起
 * 保存，使「我的收藏」在离线时也能展示基本内容。
 */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val entryKey: String,
    val itemId: String?,
    val url: String?,
    val title: String,
    val summary: String?,
    val sourceName: String?,
    val publishedAt: String?,
    val categorySlug: String?,
    val origin: String,
    val savedAt: Long,
)

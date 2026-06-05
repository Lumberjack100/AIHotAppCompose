package com.aihot.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * `/items` 条目的本地缓存。
 *
 * 同一远端条目可能出现在不同分类、搜索词或时间窗口中，因此主键包含 `queryKey`；
 * `sortIndex` 保存服务端返回顺序，避免本地按发布时间重新排序。
 */
@Entity(
    tableName = "feed_items",
    primaryKeys = ["queryKey", "itemId"],
    indices = [Index("queryKey"), Index("entryKey")],
)
data class FeedItemEntity(
    val queryKey: String,
    val itemId: String,
    val entryKey: String,
    val sortIndex: Int,
    val title: String,
    val url: String,
    val sourceName: String,
    val publishedAt: String?,
    val summary: String?,
    val categorySlug: String?,
)

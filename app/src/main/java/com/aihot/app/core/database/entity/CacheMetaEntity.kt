package com.aihot.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 精选查询缓存元数据。
 *
 * 每个 `queryKey` 独立保存 ETag 与下一页游标；ETag 只可复用于相同 query 组合，
 * 不能跨分类或搜索词共享。
 */
@Entity(tableName = "cache_meta")
data class CacheMetaEntity(
    @PrimaryKey val queryKey: String,
    val etag: String?,
    val nextCursor: String?,
    val updatedAt: Long,
)

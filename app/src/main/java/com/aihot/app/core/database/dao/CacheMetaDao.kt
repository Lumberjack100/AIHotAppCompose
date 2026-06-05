package com.aihot.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aihot.app.core.database.entity.CacheMetaEntity

/**
 * 查询缓存元数据 DAO。
 *
 * ETag 与 `nextCursor` 都按 `queryKey` 存取，供 Repository 复用 304 缓存语义。
 */
@Dao
interface CacheMetaDao {
    /**
     * 写入或更新某个查询桶的缓存元数据。
     *
     * @param meta 需要持久化的元数据。
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: CacheMetaEntity)

    /**
     * 按查询桶读取缓存元数据。
     *
     * @param queryKey 查询组合派生的缓存桶 key。
     * @return 命中的元数据，未写入时为 `null`。
     */
    @Query("SELECT * FROM cache_meta WHERE queryKey = :queryKey")
    suspend fun get(queryKey: String): CacheMetaEntity?

    /** 删除全部缓存元数据。 */
    @Query("DELETE FROM cache_meta")
    suspend fun deleteAll()
}

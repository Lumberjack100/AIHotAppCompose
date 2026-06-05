package com.aihot.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aihot.app.core.database.entity.FavoriteEntity
import kotlinx.coroutines.flow.Flow

/**
 * 收藏 DAO。
 *
 * 收藏以 `entryKey` 作为唯一键，重复收藏会覆盖同一行而不是新增重复记录。
 */
@Dao
interface FavoriteDao {
    /**
     * 插入或更新收藏快照。
     *
     * @param favorite 要保存的收藏条目。
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favorite: FavoriteEntity)

    /**
     * 按收藏时间倒序观察收藏列表。
     *
     * @return 离线可读的收藏快照流。
     */
    @Query("SELECT * FROM favorites ORDER BY savedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    /**
     * 查询某条收藏快照。
     *
     * @param entryKey 条目稳定 key。
     * @return 命中的收藏，未收藏时为 `null`。
     */
    @Query("SELECT * FROM favorites WHERE entryKey = :entryKey")
    suspend fun get(entryKey: String): FavoriteEntity?

    /**
     * 删除指定收藏。
     *
     * @param entryKey 条目稳定 key。
     */
    @Query("DELETE FROM favorites WHERE entryKey = :entryKey")
    suspend fun deleteByEntryKey(entryKey: String)
}

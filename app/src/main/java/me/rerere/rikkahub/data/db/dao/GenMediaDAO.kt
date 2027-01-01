package me.rerere.rikkahub.data.db.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import me.rerere.rikkahub.data.db.entity.GenMediaEntity

@Dao
interface GenMediaDAO {
    @Query("SELECT * FROM genmediaentity ORDER BY create_at DESC")
    fun getAll(): PagingSource<Int, GenMediaEntity>

    @Query("SELECT * FROM genmediaentity ORDER BY create_at DESC")
    suspend fun getAllMedia(): List<GenMediaEntity>

    @Insert
    suspend fun insert(media: GenMediaEntity)

    @Query("DELETE FROM genmediaentity WHERE id = :id")
    suspend fun delete(id: Int)

    @Query("UPDATE genmediaentity SET assistant_id = :assistantId WHERE id IN (:ids)")
    suspend fun updateAssistantId(ids: List<Int>, assistantId: String)

    @Query("SELECT * FROM genmediaentity WHERE assistant_id = :assistantId ORDER BY create_at DESC")
    suspend fun getMediaByAssistant(assistantId: String): List<GenMediaEntity>
}

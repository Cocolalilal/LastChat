package me.rerere.rikkahub.data.repository

import androidx.paging.PagingSource
import me.rerere.rikkahub.data.db.dao.GenMediaDAO
import me.rerere.rikkahub.data.db.entity.GenMediaEntity

class GenMediaRepository(private val dao: GenMediaDAO) {
    fun getAllMedia(): PagingSource<Int, GenMediaEntity> = dao.getAll()

    suspend fun getAllMediaList(): List<GenMediaEntity> = dao.getAllMedia()

    suspend fun insertMedia(media: GenMediaEntity) = dao.insert(media)

    suspend fun deleteMedia(id: Int) = dao.delete(id)

    suspend fun moveMediaToAssistant(ids: List<Int>, assistantId: String) {
        if (ids.isEmpty()) return
        dao.updateAssistantId(ids, assistantId)
    }

    suspend fun getMediaByAssistant(assistantId: String): List<GenMediaEntity> =
        dao.getMediaByAssistant(assistantId)
}

package com.handscript.app.data.repository

import com.handscript.app.data.local.dao.DocumentDao
import com.handscript.app.data.local.entity.DocumentEntity
import com.handscript.app.data.local.entity.DocumentPageEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DocumentRepository @Inject constructor(
    private val documentDao: DocumentDao,
) {
    fun observeDocuments(): Flow<List<DocumentEntity>> = documentDao.observeAll()

    suspend fun get(id: String): DocumentEntity? = documentDao.getById(id)

    suspend fun create(
        title: String,
        sourceType: String,
        contentJson: String,
        handwritingProfileId: String? = null,
    ): DocumentEntity {
        val now = System.currentTimeMillis()
        val entity = DocumentEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            sourceType = sourceType,
            status = "draft",
            contentJson = contentJson,
            handwritingProfileId = handwritingProfileId,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        documentDao.upsert(entity)
        return entity
    }

    suspend fun saveContent(id: String, contentJson: String, status: String = "edited") {
        val existing = documentDao.getById(id) ?: return
        documentDao.update(
            existing.copy(
                contentJson = contentJson,
                status = status,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun updateTitle(id: String, title: String) {
        val existing = documentDao.getById(id) ?: return
        documentDao.update(
            existing.copy(
                title = title,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun savePages(documentId: String, pages: List<DocumentPageEntity>) {
        documentDao.replacePages(documentId, pages)
    }

    suspend fun delete(id: String) = documentDao.delete(id)
}

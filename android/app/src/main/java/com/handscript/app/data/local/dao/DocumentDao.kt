package com.handscript.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.handscript.app.data.local.entity.DocumentEntity
import com.handscript.app.data.local.entity.DocumentPageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: DocumentEntity)

    @Query("SELECT contentJson FROM documents")
    suspend fun contents(): List<String>

    @Update
    suspend fun update(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun delete(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPages(pages: List<DocumentPageEntity>)

    @Query("SELECT * FROM document_pages WHERE documentId = :documentId ORDER BY pageIndex ASC")
    suspend fun pagesFor(documentId: String): List<DocumentPageEntity>

    @Transaction
    suspend fun replacePages(documentId: String, pages: List<DocumentPageEntity>) {
        deletePages(documentId)
        upsertPages(pages)
    }

    @Query("DELETE FROM document_pages WHERE documentId = :documentId")
    suspend fun deletePages(documentId: String)
}

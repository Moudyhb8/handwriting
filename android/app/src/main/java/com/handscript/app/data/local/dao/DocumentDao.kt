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

data class DocumentSummary(val id:String,val title:String,val updatedAtEpochMs:Long)

@Dao
interface DocumentDao {
    @Query("SELECT id, title, updatedAtEpochMs FROM documents ORDER BY updatedAtEpochMs DESC, id")
    fun summaries(): Flow<List<DocumentSummary>>

    @Insert
    suspend fun insertCopy(document: DocumentEntity)

    @Transaction
    suspend fun copyWithPages(source:String,copy:DocumentEntity) {
        require(source!=copy.id && getById(source)!=null)
        insertCopy(copy)
        val pages=pagesFor(source).map {
            it.copy(id=java.util.UUID.randomUUID().toString(),documentId=copy.id)
        }
        if(pages.isNotEmpty()) upsertPages(pages)
    }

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

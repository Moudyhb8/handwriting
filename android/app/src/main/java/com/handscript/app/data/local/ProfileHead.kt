package com.handscript.app.data.local

import androidx.room.*

@Entity
data class ProfileHead(@PrimaryKey val id: String, val revision: Long, val name: String, val updated: Long)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM ProfileHead ORDER BY updated DESC")
    suspend fun all(): List<ProfileHead>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun publish(head: ProfileHead)
    @Query("DELETE FROM ProfileHead WHERE id = :id")
    suspend fun remove(id: String)
}

package com.handscript.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.handscript.app.data.local.dao.DocumentDao
import com.handscript.app.data.local.entity.DocumentEntity
import com.handscript.app.data.local.entity.DocumentPageEntity

@Database(
    entities = [DocumentEntity::class, DocumentPageEntity::class, ProfileHead::class],
    version = 2,
    autoMigrations = [androidx.room.AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class HandScriptDatabase : RoomDatabase() {
    abstract fun profiles(): ProfileDao
    abstract fun documentDao(): DocumentDao
}

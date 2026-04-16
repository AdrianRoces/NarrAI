package com.narrai.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [JournalEntryEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class NarrAIDatabase : RoomDatabase() {
    abstract fun journalEntryDao(): JournalEntryDao
}
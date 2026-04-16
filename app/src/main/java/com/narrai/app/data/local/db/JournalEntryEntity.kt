package com.narrai.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(tableName = "journal_entries")
@TypeConverters(Converters::class)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val date: String,
    val title: String,
    val body: String,
    val tone: String,
    val moodTag: String,
    val photoUris: String,
    val calendarEvents: String,
    val isEdited: Boolean,
    val createdAt: Long
)
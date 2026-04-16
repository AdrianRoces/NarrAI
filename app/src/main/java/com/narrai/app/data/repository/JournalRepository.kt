package com.narrai.app.data.repository

import com.narrai.app.data.local.db.JournalEntryDao
import com.narrai.app.data.local.db.JournalEntryEntity
import com.narrai.app.domain.model.JournalEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class JournalRepository @Inject constructor(
    private val dao: JournalEntryDao
) {
    fun getAllEntries(): Flow<List<JournalEntry>> =
        dao.getAllEntries().map { list -> list.map { it.toDomain() } }

    suspend fun getEntryByDate(date: LocalDate): JournalEntry? =
        dao.getEntryByDate(date.toString())?.toDomain()

    suspend fun getEntryById(id: String): JournalEntry? =
        dao.getEntryById(id)?.toDomain()

    suspend fun saveEntry(entry: JournalEntry) =
        dao.insertEntry(entry.toEntity())

    suspend fun updateEntry(entry: JournalEntry) =
        dao.updateEntry(entry.toEntity())

    suspend fun deleteEntry(entry: JournalEntry) =
        dao.deleteEntry(entry.toEntity())

    private fun JournalEntryEntity.toDomain() = JournalEntry(
        id = id,
        date = LocalDate.parse(date),
        title = title,
        body = body,
        tone = tone,
        moodTag = moodTag,
        photoUris = photoUris.split("|||").filter { it.isNotEmpty() },
        calendarEvents = calendarEvents.split("|||").filter { it.isNotEmpty() },
        isEdited = isEdited,
        createdAt = createdAt
    )

    private fun JournalEntry.toEntity() = JournalEntryEntity(
        id = id.ifEmpty { UUID.randomUUID().toString() },
        date = date.toString(),
        title = title,
        body = body,
        tone = tone,
        moodTag = moodTag,
        photoUris = photoUris.joinToString("|||"),
        calendarEvents = calendarEvents.joinToString("|||"),
        isEdited = isEdited,
        createdAt = createdAt
    )
}
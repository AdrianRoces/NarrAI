package com.narrai.app.domain.model

import java.time.LocalDate

data class JournalEntry(
    val id: String,
    val date: LocalDate,
    val title: String,
    val body: String,
    val tone: String,
    val moodTag: String,
    val photoUris: List<String>,
    val calendarEvents: List<String>,
    val isEdited: Boolean,
    val createdAt: Long
)
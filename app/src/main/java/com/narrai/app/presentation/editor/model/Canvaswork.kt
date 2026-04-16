package com.narrai.app.presentation.editor.model

import kotlinx.serialization.Serializable
import com.narrai.app.presentation.ai.ChatMessage

// ChatMessage is serializable so chat history persists with the work file on disk.
// No @Transient — the entire conversation is stored in the work's JSON.
@Serializable
data class CanvasWork(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val theme: String = CanvasTheme.GRID_BEIGE.name,
    val elements: List<CanvasElement> = emptyList(),
    val thumbnailPath: String = "",
    val moodEmoji: String = "",
    val moodLabel: String = "",
    val chatHistory: List<ChatMessage> = emptyList()   // persisted — NOT @Transient
)
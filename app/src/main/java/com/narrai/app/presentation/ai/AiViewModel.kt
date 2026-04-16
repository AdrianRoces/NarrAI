package com.narrai.app.presentation.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.narrai.app.data.ai.GeminiService
import com.narrai.app.data.ai.MoodDetectionService
import com.narrai.app.data.repository.WorkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AiViewModel @Inject constructor(
    private val repository: WorkRepository
) : ViewModel() {

    private lateinit var geminiService: GeminiService
    private val moodDetectionService = MoodDetectionService()

    private var currentWorkId: String? = null

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating

    private val _detectedMood = MutableStateFlow<String?>(null)
    val detectedMood: StateFlow<String?> = _detectedMood

    fun initialize(context: Context) {
        if (!::geminiService.isInitialized) {
            // Reverted back to explicit API Key to fix the 403 / unregister build config error
            val apiKey = "AIzaSyDHU6eON7Vwoo_9H0EgxcCMACib5uy8hVw"
            geminiService = GeminiService(apiKey)
        }
    }

    fun loadChatHistoryForWork(workId: String) {
        currentWorkId = workId
        viewModelScope.launch {
            val work = repository.get(workId)
            _messages.value = work?.chatHistory ?: emptyList()
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            _messages.value = emptyList()
            saveChatHistory()
        }
    }

    private suspend fun saveChatHistory() {
        val workId = currentWorkId ?: return
        val work   = repository.get(workId) ?: return
        repository.save(work.copy(chatHistory = _messages.value))
    }

    fun editAndRegenerate(id: String, newText: String, mood: String?, context: Context) {
        viewModelScope.launch {
            val idx = _messages.value.indexOfFirst { it.id == id }
            if (idx == -1) return@launch

            val oldMsg = _messages.value[idx]
            val newMsg = oldMsg.copy(text = newText)

            val newHistory = _messages.value.take(idx).toMutableList()
            newHistory.add(newMsg)
            _messages.value = newHistory
            saveChatHistory()

            _isGenerating.value = true

            var bitmap: Bitmap? = null
            if (newMsg.imageUri != null) {
                try {
                    val stream = context.contentResolver.openInputStream(newMsg.imageUri)
                    bitmap = BitmapFactory.decodeStream(stream)
                } catch (e: Exception) {}
            }

            val conversationHistory = newHistory.dropLast(1).mapNotNull {
                when (it.type) {
                    MessageType.USER_TEXT, MessageType.USER_IMAGE -> "User: ${it.text}"
                    MessageType.AI_TEXT -> "Assistant: ${it.text}"
                }
            }

            val result = geminiService.generateNarrative(
                mood = mood,
                userPrompt = newText,
                imageBitmap = bitmap,
                conversationHistory = conversationHistory
            )

            _messages.value = _messages.value + ChatMessage(type = MessageType.AI_TEXT, text = result)
            saveChatHistory()

            _isGenerating.value = false
        }
    }

    fun generateNarrative(
        mood: String?,
        userPrompt: String,
        imageBitmap: Bitmap?,
        imageUri: Uri? = null,
        fileName: String = ""
    ) {
        viewModelScope.launch {
            _isGenerating.value = true

            // If the user only provided a mood, we explicitly formulate a conversational prompt
            val effectivePrompt = if (userPrompt.isBlank() && imageUri == null && mood != null) {
                "I'm feeling $mood."
            } else {
                userPrompt
            }

            val newUserMessages = mutableListOf<ChatMessage>()
            if (imageUri != null) {
                newUserMessages += ChatMessage(
                    type     = MessageType.USER_IMAGE,
                    imageUri = imageUri,
                    fileName = fileName,
                    text     = effectivePrompt
                )
            } else if (effectivePrompt.isNotBlank()) {
                newUserMessages += ChatMessage(type = MessageType.USER_TEXT, text = effectivePrompt)
            }

            if (newUserMessages.isNotEmpty()) {
                _messages.value = _messages.value + newUserMessages
            }

            val conversationHistory = _messages.value
                .dropLast(newUserMessages.size)
                .filter { it.type == MessageType.USER_TEXT || it.type == MessageType.AI_TEXT || it.type == MessageType.USER_IMAGE }
                .map { msg ->
                    when (msg.type) {
                        MessageType.USER_TEXT, MessageType.USER_IMAGE -> "User: ${msg.text}"
                        MessageType.AI_TEXT -> "Assistant: ${msg.text}"
                    }
                }

            val result = geminiService.generateNarrative(
                mood                = mood,
                userPrompt          = effectivePrompt,
                imageBitmap         = imageBitmap,
                conversationHistory = conversationHistory
            )

            _messages.value = _messages.value + ChatMessage(type = MessageType.AI_TEXT, text = result)
            saveChatHistory()

            _isGenerating.value = false
        }
    }

    // Priority Handling: Text first, fallback to Image
    fun detectCombinedMood(text: String, imageBitmap: Bitmap?) {
        viewModelScope.launch {
            var mood: String? = null

            if (text.isNotBlank()) {
                mood = moodDetectionService.detectMoodFromText(text)
            }

            if (mood == null && imageBitmap != null) {
                mood = moodDetectionService.detectMood(imageBitmap)
            }

            if (mood != null && _detectedMood.value != mood) {
                _detectedMood.value = mood
            }
        }
    }

    fun clearDetectedMood() { _detectedMood.value = null }
}
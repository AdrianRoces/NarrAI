package com.narrai.app.data.local.prefs

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class MoodStyle(val displayName: String, val icon: String) {
    NORMAL("Normal Mood", "😊"),
    PRO_CAT("PRO Mood - Cat", "🐱"),
    PRO_CHICK("PRO Mood - Chick", "🐥"),
    PRO_SOUL("PRO Mood - Soul", "✨")
}

@Singleton
class MoodStyleManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("mood_style_prefs", Context.MODE_PRIVATE)

    private val _currentStyle = MutableStateFlow(getSavedStyle())
    val currentStyle: StateFlow<MoodStyle> = _currentStyle.asStateFlow()

    private fun getSavedStyle(): MoodStyle {
        val styleName = prefs.getString("selected_mood_style", MoodStyle.NORMAL.name)
        return try {
            MoodStyle.valueOf(styleName ?: MoodStyle.NORMAL.name)
        } catch (e: Exception) {
            MoodStyle.NORMAL
        }
    }

    fun setMoodStyle(style: MoodStyle) {
        prefs.edit().putString("selected_mood_style", style.name).apply()
        _currentStyle.value = style
    }
}
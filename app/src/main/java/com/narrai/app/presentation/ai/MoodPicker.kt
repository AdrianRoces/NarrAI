package com.narrai.app.presentation.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.narrai.app.data.local.prefs.MoodStyle
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark

// Mood uses BASE emojis only. These are the canonical values used throughout
// the app and stored in the database. Transformation to styled emojis happens
// only at display time via transformMoodEmoji().
data class Mood(val emoji: String, val label: String)

val moods = listOf(
    Mood("😊", "Happy"),
    Mood("😢", "Sad"),
    Mood("😡", "Angry"),
    Mood("😌", "Calm"),
    Mood("😍", "Love"),
    Mood("😨", "Anxious"),
    Mood("😴", "Tired"),
)

// Floating emoji button showing current mood — displays the STYLED emoji but
// the underlying Mood object always holds the base emoji.
@Composable
fun MoodButton(
    selectedMood: Mood?,
    currentMoodStyle: MoodStyle,
    onClick: () -> Unit
) {
    val displayEmoji = selectedMood?.let {
        transformMoodEmoji(it.emoji, currentMoodStyle)
    } ?: transformMoodEmoji("😊", currentMoodStyle)

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = displayEmoji,
            fontSize = 26.sp
        )
    }
}

// Mood picker popup.
// onMoodSelected always receives a Mood with the BASE emoji — the picker
// renders styled emojis for display, but callbacks carry canonical data.
@Composable
fun MoodPicker(
    selectedMood: Mood?,
    onMoodSelected: (Mood) -> Unit,
    onDismiss: () -> Unit,
    moodStyle: MoodStyle = MoodStyle.NORMAL
) {
    Popup(
        alignment = Alignment.TopEnd,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 60.dp, end = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE0DCDC), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when (moodStyle) {
                        MoodStyle.NORMAL -> "How are you feeling?"
                        MoodStyle.PRO_CAT -> "Meow, how are you feeling today?"
                        MoodStyle.PRO_CHICK -> "Peep peep! How are you feeling?"
                        MoodStyle.PRO_SOUL -> "How does your soul feel today?"
                    },
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextDark.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                // Iterate over base moods. Display the transformed emoji but
                // always call onMoodSelected with the original base Mood object.
                moods.forEach { baseMood ->
                    val isSelected = selectedMood?.label == baseMood.label
                    val displayEmoji = transformMoodEmoji(baseMood.emoji, moodStyle)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) Color(0xFFDDE7FC)
                                else Color.Transparent
                            )
                            // Pass baseMood (with base emoji) — NOT a copy with styled emoji
                            .clickable { onMoodSelected(baseMood) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(displayEmoji, fontSize = 22.sp)
                        Text(
                            baseMood.label,
                            fontFamily = Inter,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = TextDark
                        )
                    }
                }
            }
        }
    }
}

// Single source-of-truth transformation. Always accepts a BASE emoji as input.
fun transformMoodEmoji(baseEmoji: String, style: MoodStyle): String = when (style) {
    MoodStyle.PRO_CAT -> when (baseEmoji) {
        "😊" -> "😺"; "😢" -> "😿"; "😡" -> "😾"; "😌" -> "😸"
        "😍" -> "😻"; "😨" -> "🙀"; "😴" -> "😿"; else -> baseEmoji
    }
    MoodStyle.PRO_CHICK -> when (baseEmoji) {
        "😊" -> "🐤"; "😢" -> "🐥"; "😡" -> "🐔"; else -> baseEmoji
    }
    MoodStyle.PRO_SOUL -> when (baseEmoji) {
        "😊" -> "✨"; "😢" -> "💧"; "😡" -> "⚡"; "😌" -> "🌙"
        "😍" -> "💖"; "😨" -> "🌪️"; "😴" -> "💫"; else -> baseEmoji
    }
    else -> baseEmoji
}
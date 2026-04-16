package com.narrai.app.presentation.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import com.narrai.app.data.local.prefs.MoodStyle
import com.narrai.app.data.local.prefs.MoodStyleManager
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark

data class MoodOption(val emoji: String, val label: String)

val baseMoods = listOf(
    MoodOption("😊", "Happy"),
    MoodOption("😢", "Sad"),
    MoodOption("😡", "Angry"),
    MoodOption("😌", "Calm"),
    MoodOption("😍", "Love"),
    MoodOption("😨", "Anxious"),
    MoodOption("😴", "Tired"),
)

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

// D8E5E3-complementary palette
private val DialogAccent    = Color(0xFF384A47)   // dark teal — primary actions
private val DialogAccentSoft = Color(0xFFD8E5E3)  // light teal — selections, chips
private val DialogFieldBg   = Color(0xFFF3F8F7)   // very faint teal-tinted field bg
private val DialogDivider   = Color(0xFFD8E5E3)   // teal divider

@Composable
fun SaveEntryDialog(
    currentTitle: String,
    onConfirm: (title: String, mood: MoodOption?) -> Unit,
    onDismiss: () -> Unit
) {
    val context          = LocalContext.current
    val moodStyleManager = remember { MoodStyleManager(context) }
    val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()

    var title             by remember { mutableStateOf(currentTitle) }
    var selectedMoodLabel by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Column {
                Text(
                    when (currentMoodStyle) {
                        MoodStyle.PRO_CAT   -> "Save Entry Meow"
                        MoodStyle.PRO_CHICK -> "Save Entry Peep"
                        MoodStyle.PRO_SOUL  -> "Save Your Soul Entry"
                        else                -> "Save Entry"
                    },
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 20.sp,
                    color      = TextDark
                )

                Spacer(Modifier.height(20.dp))

                Text(
                    "Title",
                    fontFamily = Inter,
                    fontSize   = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color      = TextDark.copy(alpha = 0.6f)
                )
                Spacer(Modifier.height(8.dp))

                // Title field — teal-tinted bg + teal border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DialogFieldBg)
                        .border(1.dp, DialogDivider, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (title.isEmpty()) {
                        Text(
                            "Give this entry a title...",
                            fontFamily = Inter,
                            fontSize   = 14.sp,
                            color      = TextDark.copy(alpha = 0.35f)
                        )
                    }
                    BasicTextField(
                        value         = title,
                        onValueChange = { title = it },
                        modifier      = Modifier.fillMaxWidth(),
                        textStyle     = TextStyle(
                            fontFamily = Inter,
                            fontSize   = 14.sp,
                            color      = TextDark
                        ),
                        cursorBrush = SolidColor(DialogAccent),
                        singleLine  = true
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    when (currentMoodStyle) {
                        MoodStyle.PRO_CAT   -> "How does your cat feel?"
                        MoodStyle.PRO_CHICK -> "How does your chick feel?"
                        MoodStyle.PRO_SOUL  -> "How does your soul feel?"
                        else                -> "How are you feeling?"
                    },
                    fontFamily = Inter,
                    fontSize   = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color      = TextDark.copy(alpha = 0.6f)
                )
                Spacer(Modifier.height(10.dp))

                val rows = baseMoods.chunked(4)
                rows.forEach { rowMoods ->
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowMoods.forEach { baseMood ->
                            val isSelected   = selectedMoodLabel == baseMood.label
                            val displayEmoji = transformMoodEmoji(baseMood.emoji, currentMoodStyle)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) DialogAccentSoft else DialogFieldBg
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) DialogAccent else DialogDivider,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        selectedMoodLabel = if (isSelected) null else baseMood.label
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(displayEmoji, fontSize = 22.sp)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    baseMood.label,
                                    fontFamily = Inter,
                                    fontSize   = 10.sp,
                                    color      = if (isSelected) DialogAccent else TextDark.copy(alpha = 0.7f),
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                        repeat(4 - rowMoods.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick  = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape    = RoundedCornerShape(12.dp),
                        border   = androidx.compose.foundation.BorderStroke(1.dp, DialogDivider)
                    ) {
                        Text("Cancel", fontFamily = Inter, color = TextDark.copy(alpha = 0.7f))
                    }
                    Button(
                        onClick = {
                            val baseMoodToSave = selectedMoodLabel?.let { label ->
                                baseMoods.find { it.label == label }
                            }
                            onConfirm(title.ifBlank { "Untitled" }, baseMoodToSave)
                        },
                        modifier = Modifier.weight(1f),
                        shape    = RoundedCornerShape(12.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = DialogAccent)
                    ) {
                        Text("Save", fontFamily = Inter, color = Color.White)
                    }
                }
            }
        }
    }
}
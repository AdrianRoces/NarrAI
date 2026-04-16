package com.narrai.app.presentation.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark

// ── Sticker categories ────────────────────────────────────────────────────
data class StickerCategory(val label: String, val stickers: List<String>)

val stickerCategories = listOf(
    StickerCategory(
        "Smileys", listOf(
            "😊", "😂", "🤣", "😍", "🥰", "😘", "😎", "🤩",
            "😢", "😭", "😡", "🤬", "😱", "😨", "🥺", "😴",
            "🤔", "🙄", "😏", "😒", "🥹", "😇", "🤗", "🫡",
            "😜", "🤪", "😋", "🤤", "😤", "🫠", "🥴", "😵",
            "🤯", "😳", "🥶", "🥵", "😑", "😐", "🫤", "😶",
            "🙃", "😬", "😌", "😔", "😪", "🤕", "🤒", "🤧",
        )
    ),
    StickerCategory(
        "Animals", listOf(
            "🐱", "🐶", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
            "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🐔",
            "🐧", "🐦", "🦆", "🦅", "🦉", "🦇", "🐝", "🦋",
            "🐛", "🐌", "🐞", "🐜", "🦟", "🦎", "🐍", "🐢",
            "🦕", "🦖", "🐳", "🐬", "🦭", "🐟", "🐠", "🦈",
            "🐙", "🦑", "🦐", "🦞", "🦀", "🐡", "🐚", "🐾",
        )
    ),
    StickerCategory(
        "Food", listOf(
            "🍕", "🍔", "🌮", "🌯", "🥙", "🍜", "🍝", "🍛",
            "🍣", "🍱", "🥟", "🍤", "🍙", "🍚", "🍘", "🦪",
            "🍦", "🧁", "🎂", "🍰", "🍮", "🍭", "🍬", "🍫",
            "🍩", "🍪", "🧇", "🥞", "🧈", "🍳", "🥚", "🧀",
            "☕", "🍵", "🧋", "🥤", "🍺", "🍻", "🥂", "🍷",
            "🍎", "🍊", "🍋", "🍇", "🍓", "🫐", "🍑", "🍒",
        )
    ),
    StickerCategory(
        "Nature", listOf(
            "🌸", "🌺", "🌻", "🌹", "🌷", "🌼", "💐", "🍀",
            "🌿", "🍃", "🍂", "🍁", "🌱", "🌲", "🌳", "🌴",
            "🌵", "🎋", "🎍", "🍄", "🌾", "💧", "🌊", "🌬",
            "🌀", "🌈", "⛅", "🌤", "🌥", "🌦", "🌧", "⛈",
            "🌩", "🌨", "❄️", "☃️", "⛄", "🌙", "☀️", "⭐",
            "🌟", "💫", "✨", "🔥", "🌍", "🌺", "🏔", "🏝",
        )
    ),
    StickerCategory(
        "Objects", listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "💗", "💓", "💞", "💕", "💝", "💘", "💔",
            "🎁", "🎀", "🎊", "🎉", "🎈", "🎆", "🎇", "🧨",
            "📚", "📖", "✏️", "🖊", "📝", "🗒", "📌", "📎",
            "🎵", "🎶", "🎸", "🎹", "🎺", "🥁", "🎻", "🎤",
            "🎨", "🖌", "🖼", "📷", "🎬", "🎮", "🕹", "🎯",
        )
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(
    onStickerSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            // ── Header ────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Stickers",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
                TextButton(onClick = onDismiss) {
                    Text("Done", fontFamily = Inter, color = Color(0xFF384A47))
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Category tabs ─────────────────────────────────────────
            ScrollableTabRow(
                selectedTabIndex = selectedCategory,
                containerColor = Color.White,
                contentColor = Color(0xFF384A47),
                edgePadding = 16.dp,
                divider = {},
                indicator = {}
            ) {
                stickerCategories.forEachIndexed { index, category ->
                    val isSelected = selectedCategory == index
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) Color(0xFF384A47)
                                else Color(0xFFF0EDE8)
                            )
                            .clickable { selectedCategory = index }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = category.label,
                            fontFamily = Inter,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else TextDark.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Sticker grid ──────────────────────────────────────────
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .heightIn(max = 300.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(stickerCategories[selectedCategory].stickers) { emoji ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF5F5F5))
                            .clickable { onStickerSelected(emoji) }
                    ) {
                        Text(text = emoji, fontSize = 20.sp)
                    }
                }
            }
        }
    }
}
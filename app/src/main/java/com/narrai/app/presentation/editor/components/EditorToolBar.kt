package com.narrai.app.presentation.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.narrai.app.presentation.editor.EditorTool

@Composable
fun EditorToolBar(
    selectedTool: EditorTool,
    onToolSelected: (EditorTool) -> Unit,
    onImagePick: () -> Unit,
    onThemePick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(Color(0xFFCDD9D7))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 🎨 Theme
        ToolIconButton(
            icon = Icons.Outlined.Palette,
            label = "Theme",
            selected = false,
            onClick = onThemePick
        )

        // 🖼 Image
        ToolIconButton(
            icon = Icons.Outlined.Image,
            label = "Image",
            selected = selectedTool == EditorTool.IMAGE,
            onClick = onImagePick
        )

        // 😊 Sticker
        EmojiToolButton(
            selected = selectedTool == EditorTool.STICKER,
            onClick = { onToolSelected(EditorTool.STICKER) }
        )

        // T Text
        ToolIconButton(
            icon = Icons.Outlined.TextFields,
            label = "Text",
            selected = selectedTool == EditorTool.TEXT,
            onClick = { onToolSelected(EditorTool.TEXT) }
        )

        // ◻ Shape  (replaces the old Pen/Draw tool)
        ToolIconButton(
            icon = Icons.Outlined.Category,
            label = "Shape",
            selected = selectedTool == EditorTool.SHAPE,
            onClick = { onToolSelected(EditorTool.SHAPE) }
        )
    }
}

@Composable
fun ToolIconButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) Color(0xFF384A47).copy(alpha = 0.25f)
                else Color.Transparent
            )
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color(0xFF384A47) else Color(0xFF2C3E3B),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun EmojiToolButton(
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) Color(0xFF384A47).copy(alpha = 0.25f)
                else Color.Transparent
            )
            .clickable { onClick() }
    ) {
        Text(text = "🙂", fontSize = 20.sp)
    }
}
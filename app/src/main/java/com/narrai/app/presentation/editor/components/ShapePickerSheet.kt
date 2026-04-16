package com.narrai.app.presentation.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.narrai.app.presentation.editor.model.CanvasShape
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark

// D8E5E3-complementary palette (matching SaveEntryDialog)
private val DialogAccent     = Color(0xFF384A47)   // dark teal — primary actions
private val DialogAccentSoft = Color(0xFFD8E5E3)  // light teal — selections, chips
private val DialogFieldBg    = Color(0xFFF3F8F7)   // very faint teal-tinted field bg
private val DialogDivider    = Color(0xFFD8E5E3)   // teal divider
private val DialogToolBg     = Color(0xFFE8F0EE)   // tool strip background

// ── Pastel shape color palette — matching the dialog accent ───────────────
val shapeColors = listOf(
    Color(0xFF384A47),  // dark teal (primary)
    Color(0xFFD8E5E3),  // light teal
    Color(0xFF2196F3),  // blue
    Color(0xFF90CAF9),  // pastel blue
    Color(0xFF80DEEA),  // pastel teal
    Color(0xFFA5D6A7),  // pastel green
    Color(0xFFFFD54F),  // pastel yellow
    Color(0xFFFF8A65),  // pastel orange
    Color(0xFFE57373),  // pastel red
    Color(0xFFCE93D8),  // pastel purple
    Color(0xFFF48FB1),  // pastel pink
)

@Composable
fun ShapePickerSheet(
    selectedColor: Color,
    onColorSelected: (Long) -> Unit,
    onShapeSelected: (CanvasShape) -> Unit,
    onDismiss: () -> Unit
) {
    var showColorWheel by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(Color.White)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            // Drag pill
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(38.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DialogDivider.copy(alpha = 0.5f))
                    .align(Alignment.CenterHorizontally)
            )

            // Header
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(
                    "Add a Shape",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 18.sp,
                    color      = TextDark
                )
                Text(
                    "Choose a colour, then tap a shape",
                    fontFamily = Inter,
                    fontSize   = 13.sp,
                    color      = TextDark.copy(alpha = 0.6f),
                    modifier   = Modifier.padding(top = 4.dp)
                )
            }

            // ── Color row — color wheel FIRST ─────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DialogToolBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                // Color wheel button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(DialogFieldBg)
                        .border(1.dp, DialogDivider, CircleShape)
                        .clickable { showColorWheel = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.ColorLens, null,
                        tint     = DialogAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Palette swatches
                shapeColors.forEach { color ->
                    val isSelected = colorToArgbLong(color) == colorToArgbLong(selectedColor)
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) DialogAccent else DialogDivider,
                                shape = CircleShape
                            )
                            .clickable { onColorSelected(colorToArgbLong(color)) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Shape grid ────────────────────────────────────────────────
            LazyVerticalGrid(
                columns               = GridCells.Fixed(4),
                verticalArrangement   = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding        = PaddingValues(bottom = 8.dp)
            ) {
                items(CanvasShape.entries.toList()) { shape ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier            = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onShapeSelected(shape) }
                            .background(DialogFieldBg)
                            .border(1.dp, DialogDivider, RoundedCornerShape(12.dp))
                            .padding(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector        = shape.icon,
                            contentDescription = shape.label,
                            tint               = selectedColor,
                            modifier           = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            shape.label,
                            fontFamily = Inter,
                            fontSize   = 10.sp,
                            color      = TextDark.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }

    if (showColorWheel) {
        ColorWheelDialog(
            initialColor    = selectedColor,
            onColorSelected = { newColor ->
                onColorSelected(colorToArgbLong(newColor))
                showColorWheel = false
            },
            onDismiss       = { showColorWheel = false }
        )
    }
}
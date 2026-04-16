package com.narrai.app.presentation.editor.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.narrai.app.presentation.editor.model.CanvasElement
import com.narrai.app.presentation.editor.model.TextAlign
import com.narrai.app.ui.theme.DMSerifDisplay
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark

// D8E5E3-complementary palette (matching SaveEntryDialog)
private val DialogAccent     = Color(0xFF384A47)   // dark teal — primary actions
private val DialogAccentSoft = Color(0xFFD8E5E3)  // light teal — selections, chips
private val DialogFieldBg    = Color(0xFFF3F8F7)   // very faint teal-tinted field bg
private val DialogDivider    = Color(0xFFD8E5E3)   // teal divider
private val DialogToolBg     = Color(0xFFE8F0EE)   // tool strip background

// ── Pastel text color palette — matching dialog accent ─────────────────────
val textColors = listOf(
    Color(0xFF384A47),  // dark teal (primary)
    Color(0xFFD8E5E3),  // light teal
    Color(0xFF3D2B1F),  // dark espresso
    Color(0xFF5C4033),  // warm brown
    Color(0xFFE57373),  // pastel red
    Color(0xFFFF8A65),  // pastel orange
    Color(0xFFFFD54F),  // pastel yellow
    Color(0xFFA5D6A7),  // pastel green
    Color(0xFF80DEEA),  // pastel teal
    Color(0xFF90CAF9),  // pastel blue
    Color(0xFFCE93D8),  // pastel purple
    Color(0xFFF48FB1),  // pastel pink
    Color(0xFFFFFFFF),  // white
    Color(0xFF000000),  // black
)

data class AppFont(val label: String, val family: FontFamily, val key: String)

val appFonts = listOf(
    AppFont("Serif",   DMSerifDisplay,       "serif"),
    AppFont("Sans",    Inter,                "sans"),
    AppFont("Mono",    FontFamily.Monospace, "mono"),
    AppFont("Cursive", FontFamily.Cursive,   "cursive"),
)

private enum class StyleTab { SIZE, FONT, COLOR }

@Composable
fun TextInputDialog(
    existing: CanvasElement.TextElement? = null,
    onConfirm: (
        text: String,
        fontSize: Float,
        bold: Boolean,
        italic: Boolean,
        colorArgbLong: Long,
        fontName: String,
        textAlign: TextAlign
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val initialColor = if (existing != null) argbLongToComposeColor(existing.colorArgbLong)
    else DialogAccent

    var text           by remember { mutableStateOf(existing?.text ?: "") }
    var fontSize       by remember { mutableStateOf(existing?.fontSize ?: 24f) }
    var bold           by remember { mutableStateOf(existing?.bold ?: false) }
    var italic         by remember { mutableStateOf(existing?.italic ?: false) }
    var selectedColor  by remember { mutableStateOf(initialColor) }
    var fontKey        by remember { mutableStateOf(existing?.fontName ?: "serif") }
    var textAlign      by remember { mutableStateOf(existing?.textAlign ?: TextAlign.LEFT) }
    var activeTab      by remember { mutableStateOf<StyleTab?>(null) }
    var showColorWheel by remember { mutableStateOf(false) }

    val currentFont = appFonts.find { it.key == fontKey } ?: appFonts.first()

    if (showColorWheel) {
        ColorWheelDialog(
            initialColor    = selectedColor,
            onColorSelected = { selectedColor = it },
            onDismiss       = { showColorWheel = false }
        )
    }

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
                .imePadding()
                .clickable(enabled = false) {}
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
                    if (existing != null) "Edit Text" else "Add Text",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 18.sp,
                    color      = TextDark
                )
                Text(
                    "Customize your text below",
                    fontFamily = Inter,
                    fontSize   = 13.sp,
                    color      = TextDark.copy(alpha = 0.6f),
                    modifier   = Modifier.padding(top = 4.dp)
                )
            }

            // ── Text input area ───────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DialogFieldBg)
                    .border(1.dp, DialogDivider, RoundedCornerShape(12.dp))
            ) {
                androidx.compose.foundation.text.BasicTextField(
                    value         = text,
                    onValueChange = { text = it },
                    textStyle     = TextStyle(
                        fontFamily = currentFont.family,
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle  = if (italic) FontStyle.Italic else FontStyle.Normal,
                        fontSize   = fontSize.sp,
                        color      = selectedColor
                    ),
                    modifier      = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    decorationBox = { inner ->
                        if (text.isEmpty()) {
                            Text(
                                "Start writing…",
                                style = TextStyle(
                                    fontFamily = Inter,
                                    fontSize   = fontSize.sp,
                                    color      = TextDark.copy(alpha = 0.35f)
                                )
                            )
                        }
                        inner()
                    }
                )
                if (text.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(DialogAccentSoft)
                            .clickable { text = "" }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "Clear",
                            fontFamily = Inter,
                            fontSize   = 11.sp,
                            color      = DialogAccent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Horizontal scrollable tool strip with proper grouping ────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DialogToolBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Group 1: Bold & Italic
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolButton(
                        icon = Icons.Outlined.FormatBold,
                        active = bold,
                        onClick = { bold = !bold }
                    )
                    ToolButton(
                        icon = Icons.Outlined.FormatItalic,
                        active = italic,
                        onClick = { italic = !italic }
                    )
                }

                // Divider 1
                VerticalDivider()

                // Group 2: Text Alignment (Left, Center, Right)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolButton(
                        icon = Icons.AutoMirrored.Outlined.FormatAlignLeft,
                        active = textAlign == TextAlign.LEFT,
                        onClick = { textAlign = TextAlign.LEFT }
                    )
                    ToolButton(
                        icon = Icons.Outlined.FormatAlignCenter,
                        active = textAlign == TextAlign.CENTER,
                        onClick = { textAlign = TextAlign.CENTER }
                    )
                    ToolButton(
                        icon = Icons.AutoMirrored.Outlined.FormatAlignRight,
                        active = textAlign == TextAlign.RIGHT,
                        onClick = { textAlign = TextAlign.RIGHT }
                    )
                }

                // Divider 2
                VerticalDivider()

                // Group 3: Size, Font, Color
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Size button
                    ToolButton(
                        icon = Icons.Outlined.TextFields,
                        active = activeTab == StyleTab.SIZE,
                        onClick = { activeTab = if (activeTab == StyleTab.SIZE) null else StyleTab.SIZE }
                    )

                    // Font button
                    ToolButton(
                        icon = Icons.Outlined.FontDownload,
                        active = activeTab == StyleTab.FONT,
                        onClick = { activeTab = if (activeTab == StyleTab.FONT) null else StyleTab.FONT }
                    )

                    // Color button - perfect circle, never compressed
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (selectedColor == Color.White) Color(0xFFEEEEEE)
                                else selectedColor
                            )
                            .border(
                                width = if (activeTab == StyleTab.COLOR) 3.dp else 1.5.dp,
                                color = if (activeTab == StyleTab.COLOR) DialogAccent else DialogDivider,
                                shape = CircleShape
                            )
                            .clickable {
                                activeTab = if (activeTab == StyleTab.COLOR) null else StyleTab.COLOR
                            }
                    )
                }
            }

            // ── Expandable style panel ────────────────────────────────────
            AnimatedVisibility(
                visible = activeTab != null,
                enter   = expandVertically(tween(200)),
                exit    = shrinkVertically(tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DialogAccentSoft)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    when (activeTab) {
                        StyleTab.SIZE  -> FontSizePanel(fontSize, DialogAccent) { fontSize = it }
                        StyleTab.FONT  -> FontPanel(fontKey, DialogAccent) { fontKey = it }
                        StyleTab.COLOR -> ColorPanel(
                            selectedColor = selectedColor,
                            accent        = DialogAccent,
                            onColorWheel  = { showColorWheel = true }
                        ) { selectedColor = it }
                        null -> {}
                    }
                }
            }

            // ── Action buttons ────────────────────────────────────────────
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick  = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape    = RoundedCornerShape(12.dp),
                    border   = BorderStroke(1.dp, DialogDivider)
                ) {
                    Text(
                        "Cancel",
                        fontFamily = Inter,
                        fontSize   = 13.sp,
                        color      = TextDark.copy(alpha = 0.7f)
                    )
                }
                Button(
                    onClick  = {
                        if (text.isNotBlank()) onConfirm(
                            text, fontSize, bold, italic,
                            colorToArgbLong(selectedColor), fontKey, textAlign
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = DialogAccent)
                ) {
                    Text(
                        if (existing != null) "Update" else "Add",
                        fontFamily = Inter,
                        fontSize   = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = Color.White
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

// ── Tool button component (fixed size, never shrinks) ──────────────────────
@Composable
private fun ToolButton(
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) DialogAccent else DialogFieldBg)
            .border(1.dp, DialogDivider, RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            null,
            tint = if (active) Color.White else DialogAccent,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ── Vertical divider for visual grouping ────────────────────────────────────
@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(DialogDivider)
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// PANEL COMPOSABLES
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FontSizePanel(current: Float, accent: Color, onChange: (Float) -> Unit) {
    Row(
        modifier              = Modifier.fillMaxWidth(),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        FilledIconButton(
            onClick = { onChange((current - 2f).coerceAtLeast(8f)) },
            colors  = IconButtonDefaults.filledIconButtonColors(containerColor = DialogFieldBg),
            modifier = Modifier.size(40.dp)
        ) {
            Icon(Icons.Outlined.Remove, null, tint = DialogAccent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(20.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .border(1.dp, DialogDivider, RoundedCornerShape(10.dp))
                .padding(horizontal = 24.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${current.toInt()}",
                fontFamily = Inter,
                fontSize   = 18.sp,
                fontWeight = FontWeight.Bold,
                color      = DialogAccent
            )
        }
        Spacer(Modifier.width(20.dp))
        FilledIconButton(
            onClick = { onChange((current + 2f).coerceAtMost(120f)) },
            colors  = IconButtonDefaults.filledIconButtonColors(containerColor = DialogFieldBg),
            modifier = Modifier.size(40.dp)
        ) {
            Icon(Icons.Outlined.Add, null, tint = DialogAccent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun FontPanel(currentKey: String, accent: Color, onChange: (String) -> Unit) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        appFonts.forEach { font ->
            val selected = currentKey == font.key
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) DialogAccent else DialogFieldBg)
                    .border(1.dp, DialogDivider, RoundedCornerShape(10.dp))
                    .clickable { onChange(font.key) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    font.label,
                    fontFamily = font.family,
                    fontSize   = 14.sp,
                    color      = if (selected) Color.White else DialogAccent
                )
            }
        }
    }
}

@Composable
private fun ColorPanel(
    selectedColor: Color,
    accent: Color,
    onColorWheel: () -> Unit,
    onSelect: (Color) -> Unit
) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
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
                .clickable { onColorWheel() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.ColorLens, null, tint = DialogAccent, modifier = Modifier.size(18.dp))
        }

        // Palette swatches
        textColors.forEach { color ->
            val isSel = colorToArgbLong(color) == colorToArgbLong(selectedColor)
            val bg    = if (color == Color.White) Color(0xFFF0F0F0) else color
            Box(
                modifier = Modifier
                    .size(if (isSel) 40.dp else 34.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(
                        width = if (isSel) 3.dp else 1.5.dp,
                        color = if (isSel) DialogAccent else DialogDivider,
                        shape = CircleShape
                    )
                    .clickable { onSelect(color) }
            )
        }
    }
}
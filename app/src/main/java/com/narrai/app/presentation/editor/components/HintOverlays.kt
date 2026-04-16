package com.narrai.app.presentation.editor.components

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.narrai.app.ui.theme.Inter

private data class ToolItem(
    val icon: ImageVector? = null,
    val emoji: String? = null,
    val label: String,
)

private val toolbarItems = listOf(
    ToolItem(icon = Icons.Outlined.Palette,    label = "Theme"),
    ToolItem(icon = Icons.Outlined.Image,      label = "Image"),
    ToolItem(emoji = "🙂",                     label = "Sticker"),
    ToolItem(icon = Icons.Outlined.TextFields, label = "Text"),
    ToolItem(icon = Icons.Outlined.Category,   label = "Shape"),
)

private fun isFirstLaunch(context: Context): Boolean {
    val prefs   = context.getSharedPreferences("narrai_prefs", Context.MODE_PRIVATE)
    val isFirst = prefs.getBoolean("editor_hints_shown", true)

    // Save that we've shown it, so it won't show again next time
    if (isFirst) {
        prefs.edit().putBoolean("editor_hints_shown", false).apply()
    }

    // FIX: Return the actual saved value instead of always returning 'true'
    return isFirst
}

@Composable
fun OnboardingHints(
    aiButtonRect: Rect,
    toolbarRect: Rect,
    onDone: () -> Unit
) {
    val context   = LocalContext.current
    val isNewUser = remember { isFirstLaunch(context) }

    if (!isNewUser) return

    var step    by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(true) }
    if (!visible) return

    val advance: () -> Unit = {
        if (step < 1) step++ else { visible = false; onDone() }
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(tween(180)), exit = fadeOut(tween(140))) {
        AnimatedContent(
            targetState    = step,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(130)) },
            label          = "hint"
        ) { s ->
            when (s) {
                0 -> ToolbarHintStep(toolbarRect, advance)
                1 -> AiHintStep(aiButtonRect, advance)
            }
        }
    }
}

@Composable
private fun ToolbarHintStep(toolbarRect: Rect, advance: () -> Unit) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { advance() } }
    ) {
        // Dimmed background using Spotlight effect with a precise visual cut-out
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.99f }) {
            drawRect(Color.Black.copy(alpha = 0.6f))
            if (toolbarRect != Rect.Zero) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = toolbarRect.topLeft,
                    size = toolbarRect.size,
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    blendMode = BlendMode.Clear
                )
            }
        }

        // Tooltip mathematically anchored above the toolbar overlay
        if (toolbarRect != Rect.Zero) {
            val bottomSpace = with(density) { (constraints.maxHeight - toolbarRect.top).toDp() }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomSpace + 4.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "Editor Toolbar",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF1A1A1A),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
                    )
                    Text(
                        text = "Add text, shapes, stickers, or change the background theme.",
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = Color(0xFF4A4A4A),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    )
                    toolbarItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                                when {
                                    item.icon != null -> Icon(item.icon, null, tint = Color(0xFF1A1A1A), modifier = Modifier.size(22.dp))
                                    item.emoji != null -> Text(item.emoji, fontSize = 18.sp)
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(item.label, fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 15.sp, color = Color(0xFF1A1A1A))
                        }
                    }
                }
                DownCaret()
                Spacer(Modifier.height(8.dp))
                Text("Tap anywhere to continue", fontFamily = Inter, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun AiHintStep(aiButtonRect: Rect, advance: () -> Unit) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { advance() } }
    ) {
        // Dimmed background using Spotlight effect with circular cut-out
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.99f }) {
            drawRect(Color.Black.copy(alpha = 0.6f))
            if (aiButtonRect != Rect.Zero) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = aiButtonRect.topLeft,
                    size = aiButtonRect.size,
                    cornerRadius = CornerRadius(aiButtonRect.width / 2f, aiButtonRect.height / 2f),
                    blendMode = BlendMode.Clear
                )
            }
        }

        // Tooltip anchored under the AI button with its arrow precisely centered at the target
        if (aiButtonRect != Rect.Zero) {
            val topSpace = with(density) { aiButtonRect.bottom.toDp() }
            val rightEdgeDistance = with(density) { (constraints.maxWidth - aiButtonRect.center.x).toDp() }

            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = topSpace + 6.dp, end = 16.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Shift caret right edge leftward so that the center of the caret aligns with target center
                val caretOffset = rightEdgeDistance - 16.dp - 9.dp
                UpCaret(modifier = Modifier.padding(end = caretOffset.coerceAtLeast(0.dp)))

                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        "Generate stories with AI ✨",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = Color(0xFF1A1A1A)
                    )
                }
            }
        }
    }
}

@Composable
private fun DownCaret(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 18.dp, height = 8.dp)) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width / 2f, size.height)
            close()
        }
        drawPath(path, Color.White)
    }
}

@Composable
private fun UpCaret(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 18.dp, height = 8.dp)) {
        val path = Path().apply {
            moveTo(size.width / 2f, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path, Color.White)
    }
}
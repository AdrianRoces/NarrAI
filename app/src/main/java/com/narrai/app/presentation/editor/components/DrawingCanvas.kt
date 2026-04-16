package com.narrai.app.presentation.editor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign as ComposeTextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.narrai.app.presentation.editor.EditorTool
import com.narrai.app.presentation.editor.EditorViewModel
import com.narrai.app.presentation.editor.model.*
import com.narrai.app.ui.theme.DMSerifDisplay
import com.narrai.app.ui.theme.Inter
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val HandleRed       = Color(0xFFE57373)
private val HandleBlue      = Color(0xFF90CAF9)
private val HandleGreen     = Color(0xFF80CBC4)
private val HandlePurple    = Color(0xFF9575CD)
private val HandleBorder    = Color.White
private val SelectionBorder = Color(0xFF90CAF9).copy(alpha = 0.6f)

private fun fontFamilyFor(name: String): FontFamily = when (name) {
    "sans"    -> Inter
    "mono"    -> FontFamily.Monospace
    "cursive" -> FontFamily.Cursive
    else      -> DMSerifDisplay
}

private fun TextAlign.toCompose(): ComposeTextAlign = when (this) {
    TextAlign.LEFT   -> ComposeTextAlign.Left
    TextAlign.CENTER -> ComposeTextAlign.Center
    TextAlign.RIGHT  -> ComposeTextAlign.Right
}

// ─────────────────────────────────────────────────────────────────────────────
// DRAWING CANVAS
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun DrawingCanvas(
    viewModel: EditorViewModel,
    elements: List<CanvasElement>,
    selectedElementId: String?,
    @Suppress("UNUSED_PARAMETER")
    selectedTool: EditorTool,
    theme: CanvasTheme,
    displayScale: Float,
    onRequestEditText: (String) -> Unit,
    onRequestCrop: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backgroundColor)
            .pointerInput(selectedElementId) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Release) {
                            if (!down.isConsumed) viewModel.deselectAll()
                            break
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (theme.pattern) {
                PatternType.GRID  -> drawGrid(this, theme.patternColor)
                PatternType.LINED -> drawLines(this, theme.patternColor)
                PatternType.BLANK -> {}
            }
        }

        elements.forEach { element ->
            val isSelected = element.id == selectedElementId
            when (element) {
                is CanvasElement.TextElement -> TextOverlay(
                    element = element, isSelected = isSelected, displayScale = displayScale,
                    onSelect = { viewModel.selectElement(element.id) },
                    onEdit = { onRequestEditText(element.id) },
                    onDragStart = { viewModel.startMove(element.id) },
                    onDrag = { dx, dy -> viewModel.moveElement(element.id, dx, dy) },
                    onDragEnd = { viewModel.commitMove(element.id) },
                    onTransformStart = { viewModel.startTransform(element.id) },
                    onTransform = { angle, scale -> viewModel.applyTransform(element.id, angle, scale) },
                    onTransformEnd = { viewModel.commitTransform(element.id) },
                    onDelete = { viewModel.deleteSelected() },
                    onToggleLock = { viewModel.toggleLock(element.id) },
                    onUpdateTextWidth = { newWidth -> viewModel.updateTextWidth(element.id, newWidth) }
                )
                is CanvasElement.StickerElement -> StickerOverlay(
                    element = element, isSelected = isSelected, displayScale = displayScale,
                    onSelect = { viewModel.selectElement(element.id) },
                    onDragStart = { viewModel.startMove(element.id) },
                    onDrag = { dx, dy -> viewModel.moveElement(element.id, dx, dy) },
                    onDragEnd = { viewModel.commitMove(element.id) },
                    onTransformStart = { viewModel.startTransform(element.id) },
                    onTransform = { angle, scale -> viewModel.applyTransform(element.id, angle, scale) },
                    onTransformEnd = { viewModel.commitTransform(element.id) },
                    onDelete = { viewModel.deleteSelected() },
                    onToggleLock = { viewModel.toggleLock(element.id) }
                )
                is CanvasElement.ImageElement -> ImageOverlay(
                    element = element, isSelected = isSelected, displayScale = displayScale,
                    onSelect = { viewModel.selectElement(element.id) },
                    onDragStart = { viewModel.startMove(element.id) },
                    onDrag = { dx, dy -> viewModel.moveElement(element.id, dx, dy) },
                    onDragEnd = { viewModel.commitMove(element.id) },
                    onTransformStart = { viewModel.startTransform(element.id) },
                    onTransform = { angle, scale -> viewModel.applyTransform(element.id, angle, scale) },
                    onTransformEnd = { viewModel.commitTransform(element.id) },
                    onDelete = { viewModel.deleteSelected() },
                    onToggleLock = { viewModel.toggleLock(element.id) },
                    onCrop = { onRequestCrop(element.id) }
                )
                is CanvasElement.ShapeElement -> ShapeOverlay(
                    element = element, isSelected = isSelected, displayScale = displayScale,
                    onSelect = { viewModel.selectElement(element.id) },
                    onDragStart = { viewModel.startMove(element.id) },
                    onDrag = { dx, dy -> viewModel.moveElement(element.id, dx, dy) },
                    onDragEnd = { viewModel.commitMove(element.id) },
                    onTransformStart = { viewModel.startTransform(element.id) },
                    onTransform = { angle, scale -> viewModel.applyTransform(element.id, angle, scale) },
                    onTransformEnd = { viewModel.commitTransform(element.id) },
                    onDelete = { viewModel.deleteSelected() },
                    onToggleLock = { viewModel.toggleLock(element.id) }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// DRAG HELPER - Unrotates physical deltas back to canvas space to avoid glitching
// ─────────────────────────────────────────────────────────────────────────────
private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.simpleDrag(
    displayScale: Float,
    rotation: Float,
    onDragStart: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit
) {
    onDragStart()
    do {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull() ?: break
        if (change.pressed) {
            val delta = change.positionChange()
            if (delta.x != 0f || delta.y != 0f) {
                // Transform delta from local rotated space back to parent un-rotated space
                val angleRad = rotation * (kotlin.math.PI.toFloat() / 180f)
                val dxRaw = delta.x * kotlin.math.cos(angleRad) - delta.y * kotlin.math.sin(angleRad)
                val dyRaw = delta.x * kotlin.math.sin(angleRad) + delta.y * kotlin.math.cos(angleRad)

                onDrag(dxRaw / displayScale, dyRaw / displayScale)
                change.consume()
            }
        }
    } while (event.changes.any { it.pressed })
    onDragEnd()
}

// ─────────────────────────────────────────────────────────────────────────────
// TEXT OVERLAY
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun TextOverlay(
    element: CanvasElement.TextElement,
    isSelected: Boolean,
    displayScale: Float,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onTransformStart: () -> Unit,
    onTransform: (Float, Float) -> Unit,
    onTransformEnd: () -> Unit,
    onDelete: () -> Unit,
    onToggleLock: () -> Unit,
    onUpdateTextWidth: (Float) -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()

    val textStyle = TextStyle(
        fontFamily = fontFamilyFor(element.fontName),
        fontWeight = if (element.bold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (element.italic) FontStyle.Italic else FontStyle.Normal,
        fontSize = (element.fontSize * displayScale).sp
    )

    val measuredWidth = remember(element.text, textStyle) {
        textMeasurer.measure(element.text, textStyle).size.width.toFloat()
    }

    val paddingPx = with(density) { 12.dp.toPx() } // Box padding is 6.dp (*2 sides)
    // Add 2px buffer to ensure anti-aliasing bounds don't cause text wrapping
    val finalWidth = if (element.textWidth > 0f) element.textWidth else (measuredWidth + paddingPx + 2f) / displayScale
    val scaledWidthDp = with(density) { (finalWidth * displayScale).toDp() }
    val scaledFontSp = (element.fontSize * displayScale).sp
    val handleOffset = 14.dp
    var centerX by remember { mutableStateOf(0f) }
    var centerY by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .offset { IntOffset((element.x * displayScale).roundToInt(), (element.y * displayScale).roundToInt()) }
            .graphicsLayer { rotationZ = element.rotation }
            .onGloballyPositioned { c ->
                val p = c.positionInWindow()
                centerX = p.x + c.size.width / 2f
                centerY = p.y + c.size.height / 2f
            }
    ) {
        Box(
            modifier = Modifier
                .width(scaledWidthDp)
                .wrapContentHeight()
                .then(if (isSelected) Modifier.border(1.dp, SelectionBorder, RoundedCornerShape(4.dp)) else Modifier)
                .padding(6.dp)
                .pointerInput(element.id, isSelected, element.isLocked) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false); down.consume()
                        if (!isSelected) {
                            onSelect()
                            while (true) { val ev = awaitPointerEvent(); if (!ev.changes.any { it.pressed }) break; ev.changes.forEach { it.consume() } }
                            return@awaitEachGesture
                        }
                        if (!element.isLocked) {
                            simpleDrag(displayScale, element.rotation, onDragStart, onDrag, onDragEnd)
                        } else {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (!ev.changes.any { it.pressed }) break
                                ev.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
        ) {
            Text(
                text = element.text,
                fontFamily = fontFamilyFor(element.fontName),
                fontWeight = if (element.bold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (element.italic) FontStyle.Italic else FontStyle.Normal,
                fontSize = scaledFontSp,
                color = argbLongToComposeColor(element.colorArgbLong),
                textAlign = element.textAlign.toCompose(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (isSelected) {
            // Always show the lock/unlock button at TopCenter when selected
            HandleButton(
                modifier = Modifier.align(Alignment.TopCenter).offset(y = -handleOffset),
                color = if (element.isLocked) Color(0xFFFFA726) else Color(0xFFB0BEC5),
                icon = if (element.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                iconSize = 13.dp,
                onClick = onToggleLock
            )

            // Hide other interactive handles if it is locked
            if (!element.isLocked) {
                HandleButton(
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = handleOffset, y = -handleOffset),
                    color = HandleRed, icon = Icons.Outlined.Close, iconSize = 13.dp, onClick = onDelete
                )
                HandleButton(
                    modifier = Modifier.align(Alignment.TopStart).offset(x = -handleOffset, y = -handleOffset),
                    color = HandleBlue, icon = Icons.Outlined.Edit, iconSize = 13.dp, onClick = onEdit
                )
                RotationHandle(
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = handleOffset, y = handleOffset),
                    currentRotation = element.rotation, getCenterX = { centerX }, getCenterY = { centerY },
                    onTransformStart = onTransformStart, onTransform = onTransform, onTransformEnd = onTransformEnd
                )
                WidthHandle(
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = -handleOffset, y = 0.dp),
                    currentWidth = finalWidth, displayScale = displayScale, onWidthChange = onUpdateTextWidth,
                    onTransformStart = onTransformStart, onTransformEnd = onTransformEnd
                )
                WidthHandle(
                    modifier = Modifier.align(Alignment.CenterEnd).offset(x = handleOffset, y = 0.dp),
                    currentWidth = finalWidth, displayScale = displayScale, onWidthChange = onUpdateTextWidth,
                    onTransformStart = onTransformStart, onTransformEnd = onTransformEnd, isRight = true
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// STICKER OVERLAY
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun StickerOverlay(
    element: CanvasElement.StickerElement,
    isSelected: Boolean,
    displayScale: Float,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onTransformStart: () -> Unit,
    onTransform: (Float, Float) -> Unit,
    onTransformEnd: () -> Unit,
    onDelete: () -> Unit,
    onToggleLock: () -> Unit
) {
    val handleOffset = 14.dp
    var centerX by remember { mutableStateOf(0f) }
    var centerY by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .offset { IntOffset((element.x * displayScale).roundToInt(), (element.y * displayScale).roundToInt()) }
            .graphicsLayer { rotationZ = element.rotation }
            .onGloballyPositioned { c ->
                val p = c.positionInWindow()
                centerX = p.x + c.size.width / 2f
                centerY = p.y + c.size.height / 2f
            }
    ) {
        Box(
            modifier = Modifier
                .wrapContentSize() // Let the text dictate the actual box size to prevent clipping
                .then(if (isSelected) Modifier.border(1.dp, SelectionBorder, RoundedCornerShape(6.dp)) else Modifier)
                .padding(8.dp) // Provide breathing room so emojis aren't choked by the border
                .pointerInput(element.id, isSelected, element.isLocked) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false); down.consume()
                        if (!isSelected) {
                            onSelect()
                            while (true) { val ev = awaitPointerEvent(); if (!ev.changes.any { it.pressed }) break; ev.changes.forEach { it.consume() } }
                            return@awaitEachGesture
                        }
                        if (!element.isLocked) {
                            simpleDrag(displayScale, element.rotation, onDragStart, onDrag, onDragEnd)
                        } else {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (!ev.changes.any { it.pressed }) break
                                ev.changes.forEach { it.consume() }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = element.emoji,
                fontSize = (element.size * displayScale).sp,
                textAlign = ComposeTextAlign.Center,
                style = TextStyle(
                    // Turn off native Android font padding which causes top/bottom clipping on large emojis
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                        alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                        trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.None
                    )
                )
            )
        }

        if (isSelected) {
            HandleButton(
                modifier = Modifier.align(Alignment.TopCenter).offset(y = -handleOffset),
                color = if (element.isLocked) Color(0xFFFFA726) else Color(0xFFB0BEC5),
                icon = if (element.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                iconSize = 13.dp,
                onClick = onToggleLock
            )

            if (!element.isLocked) {
                HandleButton(
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = handleOffset, y = -handleOffset),
                    color = HandleRed, icon = Icons.Outlined.Close, iconSize = 13.dp, onClick = onDelete
                )
                RotationHandle(
                    modifier = Modifier.align(Alignment.TopStart).offset(x = -handleOffset, y = -handleOffset),
                    currentRotation = element.rotation, getCenterX = { centerX }, getCenterY = { centerY },
                    onTransformStart = onTransformStart, onTransform = onTransform, onTransformEnd = onTransformEnd
                )
                ResizeHandle(
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = handleOffset, y = handleOffset),
                    currentRotation = element.rotation, getCenterX = { centerX }, getCenterY = { centerY },
                    onTransformStart = onTransformStart, onTransform = onTransform, onTransformEnd = onTransformEnd
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// IMAGE OVERLAY
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ImageOverlay(
    element: CanvasElement.ImageElement,
    isSelected: Boolean,
    displayScale: Float,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onTransformStart: () -> Unit,
    onTransform: (Float, Float) -> Unit,
    onTransformEnd: () -> Unit,
    onDelete: () -> Unit,
    onToggleLock: () -> Unit,
    onCrop: () -> Unit
) {
    val density = LocalDensity.current
    val handleOffset = 14.dp
    var centerX by remember { mutableStateOf(0f) }
    var centerY by remember { mutableStateOf(0f) }

    val cropL = element.cropLeft.coerceIn(0f, 0.99f)
    val cropT = element.cropTop.coerceIn(0f, 0.99f)
    val cropR = element.cropRight.coerceIn(cropL + 0.01f, 1f)
    val cropB = element.cropBottom.coerceIn(cropT + 0.01f, 1f)
    val cropW = (cropR - cropL).coerceAtLeast(0.01f)
    val cropH = (cropB - cropT).coerceAtLeast(0.01f)

    val visW = element.width * displayScale
    val visH = element.height * displayScale
    val fullW = visW / cropW
    val fullH = visH / cropH
    val offX = -cropL * fullW
    val offY = -cropT * fullH

    val visDp = with(density) { visW.toDp() to visH.toDp() }
    val fullDp = with(density) { fullW.toDp() to fullH.toDp() }
    val offDp = with(density) { offX.toDp() to offY.toDp() }

    Box(
        modifier = Modifier
            .offset { IntOffset((element.x * displayScale).roundToInt(), (element.y * displayScale).roundToInt()) }
            .graphicsLayer { rotationZ = element.rotation }
            .onGloballyPositioned { c ->
                val p = c.positionInWindow()
                centerX = p.x + c.size.width / 2f
                centerY = p.y + c.size.height / 2f
            }
    ) {
        Box(
            modifier = Modifier
                .size(visDp.first, visDp.second)
                .then(if (isSelected) Modifier.border(1.dp, SelectionBorder, RoundedCornerShape(6.dp)) else Modifier)
                .clip(RoundedCornerShape(6.dp)).clipToBounds()
                .pointerInput(element.id, isSelected, element.isLocked) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false); down.consume()
                        if (!isSelected) {
                            onSelect()
                            while (true) { val ev = awaitPointerEvent(); if (!ev.changes.any { it.pressed }) break; ev.changes.forEach { it.consume() } }
                            return@awaitEachGesture
                        }
                        if (!element.isLocked) {
                            simpleDrag(displayScale, element.rotation, onDragStart, onDrag, onDragEnd)
                        } else {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (!ev.changes.any { it.pressed }) break
                                ev.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
        ) {
            AsyncImage(
                model = File(element.uri), contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.offset(offDp.first, offDp.second).size(fullDp.first, fullDp.second)
            )
        }

        if (isSelected) {
            HandleButton(
                modifier = Modifier.align(Alignment.TopCenter).offset(y = -handleOffset),
                color = if (element.isLocked) Color(0xFFFFA726) else Color(0xFFB0BEC5),
                icon = if (element.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                iconSize = 13.dp,
                onClick = onToggleLock
            )

            if (!element.isLocked) {
                HandleButton(
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = handleOffset, y = -handleOffset),
                    color = HandleRed, icon = Icons.Outlined.Close, iconSize = 13.dp, onClick = onDelete
                )
                HandleButton(
                    modifier = Modifier.align(Alignment.BottomStart).offset(x = -handleOffset, y = handleOffset),
                    color = Color(0xFF78909C), icon = Icons.Outlined.Crop, iconSize = 13.dp, onClick = onCrop
                )
                RotationHandle(
                    modifier = Modifier.align(Alignment.TopStart).offset(x = -handleOffset, y = -handleOffset),
                    currentRotation = element.rotation, getCenterX = { centerX }, getCenterY = { centerY },
                    onTransformStart = onTransformStart, onTransform = onTransform, onTransformEnd = onTransformEnd
                )
                ResizeHandle(
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = handleOffset, y = handleOffset),
                    currentRotation = element.rotation, getCenterX = { centerX }, getCenterY = { centerY },
                    onTransformStart = onTransformStart, onTransform = onTransform, onTransformEnd = onTransformEnd
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SHAPE OVERLAY
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ShapeOverlay(
    element: CanvasElement.ShapeElement,
    isSelected: Boolean,
    displayScale: Float,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onTransformStart: () -> Unit,
    onTransform: (Float, Float) -> Unit,
    onTransformEnd: () -> Unit,
    onDelete: () -> Unit,
    onToggleLock: () -> Unit
) {
    val density = LocalDensity.current
    val scaledSizeDp = with(density) { (element.size * displayScale).toDp() }
    val handleOffset = 14.dp
    var centerX by remember { mutableStateOf(0f) }
    var centerY by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .offset { IntOffset((element.x * displayScale).roundToInt(), (element.y * displayScale).roundToInt()) }
            .graphicsLayer { rotationZ = element.rotation }
            .onGloballyPositioned { c ->
                val p = c.positionInWindow()
                centerX = p.x + c.size.width / 2f
                centerY = p.y + c.size.height / 2f
            }
    ) {
        Box(
            modifier = Modifier
                .size(scaledSizeDp)
                .then(if (isSelected) Modifier.border(1.dp, SelectionBorder, RoundedCornerShape(6.dp)) else Modifier)
                .padding(4.dp)
                .pointerInput(element.id, isSelected, element.isLocked) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false); down.consume()
                        if (!isSelected) {
                            onSelect()
                            while (true) { val ev = awaitPointerEvent(); if (!ev.changes.any { it.pressed }) break; ev.changes.forEach { it.consume() } }
                            return@awaitEachGesture
                        }
                        if (!element.isLocked) {
                            simpleDrag(displayScale, element.rotation, onDragStart, onDrag, onDragEnd)
                        } else {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (!ev.changes.any { it.pressed }) break
                                ev.changes.forEach { it.consume() }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = element.shape.icon, contentDescription = element.shape.label,
                tint = argbLongToComposeColor(element.colorArgbLong), modifier = Modifier.fillMaxSize().padding(4.dp)
            )
        }

        if (isSelected) {
            HandleButton(
                modifier = Modifier.align(Alignment.TopCenter).offset(y = -handleOffset),
                color = if (element.isLocked) Color(0xFFFFA726) else Color(0xFFB0BEC5),
                icon = if (element.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                iconSize = 13.dp,
                onClick = onToggleLock
            )

            if (!element.isLocked) {
                HandleButton(
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = handleOffset, y = -handleOffset),
                    color = HandleRed, icon = Icons.Outlined.Close, iconSize = 13.dp, onClick = onDelete
                )
                RotationHandle(
                    modifier = Modifier.align(Alignment.TopStart).offset(x = -handleOffset, y = -handleOffset),
                    currentRotation = element.rotation, getCenterX = { centerX }, getCenterY = { centerY },
                    onTransformStart = onTransformStart, onTransform = onTransform, onTransformEnd = onTransformEnd
                )
                ResizeHandle(
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = handleOffset, y = handleOffset),
                    currentRotation = element.rotation, getCenterX = { centerX }, getCenterY = { centerY },
                    onTransformStart = onTransformStart, onTransform = onTransform, onTransformEnd = onTransformEnd
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// REUSABLE HANDLE BUTTON
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HandleButton(
    modifier: Modifier, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconSize: androidx.compose.ui.unit.Dp, onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(26.dp).clip(CircleShape).background(color)
            .border(2.dp, HandleBorder, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture { val d = awaitFirstDown(); d.consume(); onClick() }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ROTATION HANDLE
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun RotationHandle(
    modifier: Modifier,
    currentRotation: Float,
    getCenterX: () -> Float,
    getCenterY: () -> Float,
    onTransformStart: () -> Unit,
    onTransform: (angleDeg: Float, scaleFactor: Float) -> Unit,
    onTransformEnd: () -> Unit
) {
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(
        modifier = modifier.size(26.dp).clip(CircleShape).background(HandleBlue)
            .border(2.dp, HandleBorder, CircleShape)
            .onGloballyPositioned { handleCoords = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    onTransformStart()

                    val hc = handleCoords ?: return@awaitEachGesture
                    val cX = getCenterX()
                    val cY = getCenterY()
                    var fingerPos = hc.localToWindow(down.position)

                    val startAngle = kotlin.math.atan2(fingerPos.y - cY, fingerPos.x - cX)
                    val startRotation = currentRotation

                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.pressed) {
                            val delta = change.positionChange()
                            if (delta.x != 0f || delta.y != 0f) {
                                // Translate local movement deltas to true window coordinates
                                val angleRad = currentRotation * (kotlin.math.PI.toFloat() / 180f)
                                val dxRaw = delta.x * kotlin.math.cos(angleRad) - delta.y * kotlin.math.sin(angleRad)
                                val dyRaw = delta.x * kotlin.math.sin(angleRad) + delta.y * kotlin.math.cos(angleRad)

                                fingerPos = Offset(fingerPos.x + dxRaw, fingerPos.y + dyRaw)

                                val currentAngle = kotlin.math.atan2(fingerPos.y - cY, fingerPos.x - cX)
                                val angleDelta = currentAngle - startAngle
                                val deltaDeg = angleDelta * (180f / kotlin.math.PI.toFloat())

                                onTransform(startRotation + deltaDeg, 1f)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    onTransformEnd()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.Sync, null, tint = Color.White, modifier = Modifier.size(15.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// RESIZE HANDLE
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ResizeHandle(
    modifier: Modifier,
    currentRotation: Float,
    getCenterX: () -> Float,
    getCenterY: () -> Float,
    onTransformStart: () -> Unit,
    onTransform: (angleDeg: Float, scaleFactor: Float) -> Unit,
    onTransformEnd: () -> Unit
) {
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(
        modifier = modifier.size(26.dp).clip(CircleShape).background(HandleGreen)
            .border(2.dp, HandleBorder, CircleShape)
            .onGloballyPositioned { handleCoords = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    onTransformStart()

                    val hc = handleCoords ?: return@awaitEachGesture
                    val cX = getCenterX()
                    val cY = getCenterY()
                    var fingerPos = hc.localToWindow(down.position)

                    val startDist = sqrt((fingerPos.x - cX) * (fingerPos.x - cX) + (fingerPos.y - cY) * (fingerPos.y - cY)).coerceAtLeast(1f)
                    val startRotation = currentRotation

                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.pressed) {
                            val delta = change.positionChange()
                            if (delta.x != 0f || delta.y != 0f) {
                                // Translate local movement deltas to true window coordinates
                                val angleRad = currentRotation * (kotlin.math.PI.toFloat() / 180f)
                                val dxRaw = delta.x * kotlin.math.cos(angleRad) - delta.y * kotlin.math.sin(angleRad)
                                val dyRaw = delta.x * kotlin.math.sin(angleRad) + delta.y * kotlin.math.cos(angleRad)

                                fingerPos = Offset(fingerPos.x + dxRaw, fingerPos.y + dyRaw)

                                val curDist = sqrt((fingerPos.x - cX) * (fingerPos.x - cX) + (fingerPos.y - cY) * (fingerPos.y - cY)).coerceAtLeast(1f)
                                val newScale = curDist / startDist
                                onTransform(startRotation, newScale)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    onTransformEnd()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.OpenInFull, null, tint = Color.White, modifier = Modifier.size(13.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// WIDTH HANDLE
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun WidthHandle(
    modifier: Modifier,
    currentWidth: Float,
    displayScale: Float,
    onWidthChange: (Float) -> Unit,
    onTransformStart: () -> Unit,
    onTransformEnd: () -> Unit,
    isRight: Boolean = false
) {
    Box(
        modifier = modifier.size(20.dp).clip(CircleShape).background(HandlePurple)
            .border(2.dp, HandleBorder, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    onTransformStart()

                    var currentW = currentWidth

                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.pressed) {
                            val delta = change.positionChange()
                            if (delta.x != 0f || delta.y != 0f) {
                                // Accumulate width deltas directly to bypass jitter
                                currentW += (delta.x / displayScale)
                                // Enable extremely wide text blocks by significantly increasing bounds
                                val newWidth = currentW.coerceIn(60f, CanvasConstants.WIDTH * 2.5f)
                                onWidthChange(newWidth)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    onTransformEnd()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.DragHandle, null, tint = Color.White, modifier = Modifier.size(12.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// BACKGROUND PATTERNS
// ─────────────────────────────────────────────────────────────────────────────
private fun drawGrid(scope: DrawScope, color: Color) {
    val sp = 20.dp.toPx(scope)
    var y = 0f; while (y <= scope.size.height) { scope.drawLine(color, Offset(0f, y), Offset(scope.size.width, y), 0.5f); y += sp }
    var x = 0f; while (x <= scope.size.width) { scope.drawLine(color, Offset(x, 0f), Offset(x, scope.size.height), 0.5f); x += sp }
}

private fun drawLines(scope: DrawScope, color: Color) {
    val sp = 28.dp.toPx(scope)
    var y = sp
    while (y <= scope.size.height) { scope.drawLine(color, Offset(0f, y), Offset(scope.size.width, y), 0.5f); y += sp }
}

private fun androidx.compose.ui.unit.Dp.toPx(s: DrawScope) = value * s.density
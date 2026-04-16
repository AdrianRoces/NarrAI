package com.narrai.app.presentation.editor.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// D8E5E3-complementary palette (matching SaveEntryDialog)
private val DialogAccent     = Color(0xFF384A47)   // dark teal — primary actions
private val DialogAccentSoft = Color(0xFFD8E5E3)  // light teal — selections, chips
private val DialogFieldBg    = Color(0xFFF3F8F7)   // very faint teal-tinted field bg
private val DialogDivider    = Color(0xFFD8E5E3)   // teal divider
private val DialogSurface    = Color(0xFF1C1C1E)   // dark surface for image preview

@Composable
fun ImageCropDialog(
    imageUri: String,
    initialLeft: Float = 0f,
    initialTop: Float = 0f,
    initialRight: Float = 1f,
    initialBottom: Float = 1f,
    onConfirm: (left: Float, top: Float, right: Float, bottom: Float) -> Unit,
    onDismiss: () -> Unit
) {
    var cropL by remember { mutableStateOf(initialLeft) }
    var cropT by remember { mutableStateOf(initialTop) }
    var cropR by remember { mutableStateOf(initialRight) }
    var cropB by remember { mutableStateOf(initialBottom) }

    // Preview container size in pixels (set via onSizeChanged)
    var containerW by remember { mutableIntStateOf(0) }
    var containerH by remember { mutableIntStateOf(0) }

    // Actual image intrinsic dimensions
    var intrinsicW by remember { mutableIntStateOf(0) }
    var intrinsicH by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current

    // Read intrinsic size from the file using BitmapFactory (IO thread, no full decode)
    LaunchedEffect(imageUri) {
        withContext(Dispatchers.IO) {
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                // imageUri at this point is always a local file path (EditorViewModel copies it)
                BitmapFactory.decodeFile(imageUri, opts)
                if (opts.outWidth > 0 && opts.outHeight > 0) {
                    intrinsicW = opts.outWidth
                    intrinsicH = opts.outHeight
                }
            } catch (_: Exception) {}
        }
    }

    // Compute the actual rendered image rect (ContentScale.Fit = letterbox/pillarbox)
    // All values are in PIXELS relative to the preview Box.
    val imageRect = remember(containerW, containerH, intrinsicW, intrinsicH) {
        computeFitRect(containerW, containerH, intrinsicW, intrinsicH)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color.White)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            // Drag pill
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(40.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DialogDivider.copy(alpha = 0.5f))
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(8.dp))

            // Header
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(
                    "Crop Image",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 18.sp,
                    color      = TextDark
                )
                Text(
                    "Adjust the crop area by dragging the corners",
                    fontFamily = Inter,
                    fontSize   = 13.sp,
                    color      = TextDark.copy(alpha = 0.6f),
                    modifier   = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            // ── Preview box ───────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DialogSurface)
                    .border(1.dp, DialogDivider, RoundedCornerShape(12.dp))
                    .onSizeChanged { sz ->
                        containerW = sz.width
                        containerH = sz.height
                    }
            ) {
                // Full image rendered with Fit scale
                AsyncImage(
                    model              = imageUri,
                    contentDescription = null,
                    contentScale       = ContentScale.Fit,
                    modifier           = Modifier.fillMaxSize()
                )

                // Only draw overlay once we have both sizes
                if (imageRect.w > 0 && imageRect.h > 0) {
                    val iX = imageRect.x.toFloat()
                    val iY = imageRect.y.toFloat()
                    val iW = imageRect.w.toFloat()
                    val iH = imageRect.h.toFloat()

                    // Crop window in pixel coords inside the image rect
                    val lPx = iX + cropL * iW
                    val tPx = iY + cropT * iH
                    val rPx = iX + cropR * iW
                    val bPx = iY + cropB * iH
                    val cW  = rPx - lPx
                    val cH  = bPx - tPx

                    val dim = Color.Black.copy(alpha = 0.55f)

                    // Top dimmer (above crop window, within image)
                    if (tPx > iY) Box(
                        Modifier
                            .offset { IntOffset(iX.roundToInt(), iY.roundToInt()) }
                            .size(with(density) { iW.toDp() }, with(density) { (tPx - iY).toDp() })
                            .background(dim)
                    )
                    // Bottom dimmer
                    if (bPx < iY + iH) Box(
                        Modifier
                            .offset { IntOffset(iX.roundToInt(), bPx.roundToInt()) }
                            .size(with(density) { iW.toDp() }, with(density) { (iY + iH - bPx).toDp() })
                            .background(dim)
                    )
                    // Left dimmer (between top and bottom bands)
                    if (lPx > iX) Box(
                        Modifier
                            .offset { IntOffset(iX.roundToInt(), tPx.roundToInt()) }
                            .size(with(density) { (lPx - iX).toDp() }, with(density) { cH.toDp() })
                            .background(dim)
                    )
                    // Right dimmer
                    if (rPx < iX + iW) Box(
                        Modifier
                            .offset { IntOffset(rPx.roundToInt(), tPx.roundToInt()) }
                            .size(with(density) { (iX + iW - rPx).toDp() }, with(density) { cH.toDp() })
                            .background(dim)
                    )

                    // Crop border
                    Box(
                        Modifier
                            .offset { IntOffset(lPx.roundToInt(), tPx.roundToInt()) }
                            .size(with(density) { cW.toDp() }, with(density) { cH.toDp() })
                            .border(2.dp, Color.White, RoundedCornerShape(4.dp))
                    )

                    val hs = 24f // handle half-size in px
                    CropHandle(lPx - hs, tPx - hs, DialogAccent) { dx, dy ->
                        cropL = (cropL + dx / iW).coerceIn(0f, cropR - 0.02f)
                        cropT = (cropT + dy / iH).coerceIn(0f, cropB - 0.02f)
                    }
                    CropHandle(rPx - hs, tPx - hs, DialogAccent) { dx, dy ->
                        cropR = (cropR + dx / iW).coerceIn(cropL + 0.02f, 1f)
                        cropT = (cropT + dy / iH).coerceIn(0f, cropB - 0.02f)
                    }
                    CropHandle(lPx - hs, bPx - hs, DialogAccent) { dx, dy ->
                        cropL = (cropL + dx / iW).coerceIn(0f, cropR - 0.02f)
                        cropB = (cropB + dy / iH).coerceIn(cropT + 0.02f, 1f)
                    }
                    CropHandle(rPx - hs, bPx - hs, DialogAccent) { dx, dy ->
                        cropR = (cropR + dx / iW).coerceIn(cropL + 0.02f, 1f)
                        cropB = (cropB + dy / iH).coerceIn(cropT + 0.02f, 1f)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Action buttons ────────────────────────────────────────────
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Reset button
                OutlinedButton(
                    onClick  = { cropL = 0f; cropT = 0f; cropR = 1f; cropB = 1f },
                    modifier = Modifier.weight(1f),
                    shape    = RoundedCornerShape(12.dp),
                    border   = androidx.compose.foundation.BorderStroke(1.dp, DialogDivider)
                ) {
                    Text(
                        "Reset",
                        fontFamily = Inter,
                        fontSize   = 13.sp,
                        color      = DialogAccent,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Cancel button
                OutlinedButton(
                    onClick  = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape    = RoundedCornerShape(12.dp),
                    border   = androidx.compose.foundation.BorderStroke(1.dp, DialogDivider)
                ) {
                    Text(
                        "Cancel",
                        fontFamily = Inter,
                        fontSize   = 13.sp,
                        color      = TextDark.copy(alpha = 0.7f)
                    )
                }

                // Apply button
                Button(
                    onClick  = { onConfirm(cropL, cropT, cropR, cropB) },
                    modifier = Modifier.weight(1f),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = DialogAccent)
                ) {
                    Text(
                        "Apply",
                        fontFamily = Inter,
                        fontSize   = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = Color.White
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Compute the rect of the image rendered by ContentScale.Fit inside a container.
// All values are in pixels (same unit as onSizeChanged).
// ─────────────────────────────────────────────────────────────────────────────
private data class FitRect(val x: Int, val y: Int, val w: Int, val h: Int)

private fun computeFitRect(cw: Int, ch: Int, iw: Int, ih: Int): FitRect {
    if (cw <= 0 || ch <= 0 || iw <= 0 || ih <= 0) return FitRect(0, 0, cw, ch)
    val scale = min(cw.toFloat() / iw, ch.toFloat() / ih)
    val rw = (iw * scale).roundToInt()
    val rh = (ih * scale).roundToInt()
    val rx = (cw - rw) / 2
    val ry = (ch - rh) / 2
    return FitRect(rx, ry, rw, rh)
}

// ─────────────────────────────────────────────────────────────────────────────
// CROP CORNER HANDLE
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun CropHandle(
    offsetX: Float,
    offsetY: Float,
    accentColor: Color,
    onDrag: (dx: Float, dy: Float) -> Unit
) {
    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .size(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(2.dp, accentColor, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    do {
                        val event  = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.pressed) {
                            val dx = change.position.x - change.previousPosition.x
                            val dy = change.position.y - change.previousPosition.y
                            if (abs(dx) > 0.3f || abs(dy) > 0.3f) {
                                onDrag(dx, dy)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    )
}
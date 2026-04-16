package com.narrai.app.presentation.editor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark
import kotlin.math.*

@Composable
fun ColorWheelDialog(
    initialColor: Color,
    onColorSelected: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    var currentHue        by remember { mutableStateOf(initialColor.hsvHue) }
    var currentSaturation by remember { mutableStateOf(initialColor.hsvSat) }
    var currentBrightness by remember { mutableStateOf(initialColor.hsvVal) }

    val selectedColor = Color.hsv(currentHue, currentSaturation, currentBrightness)

    // Pre-build the wheel bitmap once so we're not rebuilding each frame.
    // Rebuilt only when brightness changes.
    val wheelBitmap = remember(currentBrightness) {
        buildWheelBitmap(size = 512, brightness = currentBrightness)
    }
    val wheelImageBitmap = remember(wheelBitmap) {
        wheelBitmap.asImageBitmap()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape  = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier            = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Choose Color",
                    fontFamily = Inter,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontSize   = 18.sp,
                    color      = TextDark
                )

                Spacer(Modifier.height(16.dp))

                // ── Filled color wheel ────────────────────────────────────
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(CircleShape)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event  = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: continue
                                    val cx     = size.width  / 2f
                                    val cy     = size.height / 2f
                                    val dx     = change.position.x - cx
                                    val dy     = change.position.y - cy
                                    val dist   = sqrt(dx * dx + dy * dy)
                                    val radius = size.width / 2f
                                    if (dist <= radius) {
                                        currentHue        = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                                        currentSaturation = (dist / radius).coerceIn(0f, 1f)
                                    }
                                    change.consume()
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Draw the pre-rendered wheel bitmap
                        drawImage(wheelImageBitmap,
                            dstOffset = androidx.compose.ui.unit.IntOffset.Zero,
                            dstSize   = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()))

                        // Indicator ring at current hue+saturation position
                        val radius = size.width / 2f
                        val rad    = currentHue * PI.toFloat() / 180f
                        val ix     = size.width  / 2f + currentSaturation * radius * cos(rad)
                        val iy     = size.height / 2f + currentSaturation * radius * sin(rad)
                        drawCircle(Color.Black, radius = 10f, center = Offset(ix, iy), style = Stroke(width = 3f))
                        drawCircle(Color.White, radius = 7f,  center = Offset(ix, iy), style = Stroke(width = 2f))
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── Brightness slider ─────────────────────────────────────
                Text(
                    "Brightness",
                    fontFamily = Inter, fontSize = 12.sp,
                    color      = TextDark.copy(alpha = 0.6f),
                    modifier   = Modifier.fillMaxWidth()
                )
                Slider(
                    value       = currentBrightness,
                    onValueChange = { currentBrightness = it },
                    valueRange  = 0f..1f,
                    colors      = SliderDefaults.colors(
                        thumbColor       = selectedColor,
                        activeTrackColor = selectedColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier            = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment   = Alignment.CenterVertically
                ) {
                    // Preview swatch
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(selectedColor)
                            .border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(8.dp))
                    )

                    Spacer(Modifier.weight(1f))

                    TextButton(onClick = onDismiss) {
                        Text("Cancel", fontFamily = Inter, color = TextDark)
                    }
                    Button(
                        onClick = { onColorSelected(selectedColor); onDismiss() },
                        colors  = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                        shape   = RoundedCornerShape(8.dp)
                    ) {
                        Text("Select", fontFamily = Inter, color = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * Builds a square bitmap of [size]×[size] where every pixel is colored by its
 * polar position: hue = angle, saturation = distance from center, value = [brightness].
 * Pixels outside the inscribed circle are transparent.
 */
private fun buildWheelBitmap(size: Int, brightness: Float): android.graphics.Bitmap {
    val bmp    = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val cx     = size / 2f
    val cy     = size / 2f
    val radius = size / 2f
    val hsv    = FloatArray(3)
    hsv[2]     = brightness

    for (y in 0 until size) {
        for (x in 0 until size) {
            val dx   = x - cx
            val dy   = y - cy
            val dist = sqrt(dx * dx + dy * dy)
            if (dist > radius) {
                bmp.setPixel(x, y, 0x00000000) // transparent outside circle
            } else {
                hsv[0] = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                hsv[1] = (dist / radius).coerceIn(0f, 1f)
                bmp.setPixel(x, y, android.graphics.Color.HSVToColor(255, hsv))
            }
        }
    }
    return bmp
}

private val Color.hsvHue: Float get() {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv[0]
}
private val Color.hsvSat: Float get() {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv[1]
}
private val Color.hsvVal: Float get() {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv[2]
}
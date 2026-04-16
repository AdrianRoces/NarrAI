package com.narrai.app.presentation.editor.components

import androidx.compose.ui.graphics.Color

// ── ARGB long helpers (single source of truth) ───────────────────────────────
fun colorToArgbLong(color: Color): Long =
    android.graphics.Color.argb(
        (color.alpha * 255).toInt(),
        (color.red * 255).toInt(),
        (color.green * 255).toInt(),
        (color.blue * 255).toInt()
    ).toLong()

fun argbLongToComposeColor(value: Long): Color {
    val argb = value.toInt()
    return Color(
        red = android.graphics.Color.red(argb) / 255f,
        green = android.graphics.Color.green(argb) / 255f,
        blue = android.graphics.Color.blue(argb) / 255f,
        alpha = android.graphics.Color.alpha(argb) / 255f
    )
}
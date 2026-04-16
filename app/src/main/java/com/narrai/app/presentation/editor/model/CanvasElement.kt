package com.narrai.app.presentation.editor.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

enum class CanvasShape(val icon: ImageVector, val label: String) {
    CIRCLE(Icons.Outlined.Circle, "Circle"),
    RECTANGLE(Icons.Outlined.Rectangle, "Rectangle"),
    STAR(Icons.Outlined.Star, "Star"),
    FAVORITE(Icons.Outlined.Favorite, "Heart"),
    BOLT(Icons.Outlined.Bolt, "Lightning"),
    CLOUD(Icons.Outlined.Cloud, "Cloud"),
    ARROW_FORWARD(Icons.Outlined.ArrowForward, "Arrow"),
    REMOVE(Icons.Outlined.Remove, "Line"),
    CHANGE_HISTORY(Icons.Outlined.ChangeHistory, "Triangle"),
    PENTAGON(Icons.Outlined.Pentagon, "Pentagon"),
    HEXAGON(Icons.Outlined.Hexagon, "Hexagon"),
    DIAMOND(Icons.Outlined.Diamond, "Diamond"),
}

enum class TextAlign { LEFT, CENTER, RIGHT }

@Serializable
sealed class CanvasElement {
    abstract val id: String
    abstract val isLocked: Boolean

    @Serializable
    @SerialName("text")
    data class TextElement(
        override val id: String,
        override val isLocked: Boolean = false,
        val text: String,
        val fontSize: Float,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val colorArgbLong: Long = 0xFF333333L,
        val fontName: String = "serif",
        val x: Float,
        val y: Float,
        // rotation in degrees, clockwise
        val rotation: Float = 0f,
        // explicit pixel width for the text box; 0 = wrap content
        val textWidth: Float = 0f,
        val textAlign: TextAlign = TextAlign.LEFT,
    ) : CanvasElement()

    @Serializable
    @SerialName("sticker")
    data class StickerElement(
        override val id: String,
        override val isLocked: Boolean = false,
        val emoji: String,
        val x: Float,
        val y: Float,
        val size: Float = 48f,
        val rotation: Float = 0f
    ) : CanvasElement()

    @Serializable
    @SerialName("image")
    data class ImageElement(
        override val id: String,
        override val isLocked: Boolean = false,
        val uri: String,
        val x: Float,
        val y: Float,
        // 0 means "use intrinsic size once loaded"
        val width: Float = 0f,
        val height: Float = 0f,
        val rotation: Float = 0f,
        // crop offsets as fraction 0..1 of the original image dimensions
        // null = no crop applied
        val cropLeft: Float = 0f,
        val cropTop: Float = 0f,
        val cropRight: Float = 1f,
        val cropBottom: Float = 1f
    ) : CanvasElement()

    @Serializable
    @SerialName("shape")
    data class ShapeElement(
        override val id: String,
        override val isLocked: Boolean = false,
        val shape: CanvasShape,
        val x: Float,
        val y: Float,
        val size: Float = 120f,
        val colorArgbLong: Long = 0xFF384A47L,
        val rotation: Float = 0f
    ) : CanvasElement()
}
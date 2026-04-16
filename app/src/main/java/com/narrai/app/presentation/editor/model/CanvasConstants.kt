package com.narrai.app.presentation.editor.model

/**
 * Fixed logical canvas dimensions — device-independent, always 3:4.
 * All element positions/sizes are stored in these units.
 * The EditorScreen scales the canvas Box to fit the screen without changing these values.
 */
object CanvasConstants {
    const val WIDTH  = 720f   // 9:16 aspect ratio
    const val HEIGHT = 1280f
    val ASPECT_RATIO = WIDTH / HEIGHT  // 0.5625f
}
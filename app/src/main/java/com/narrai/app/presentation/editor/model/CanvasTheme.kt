package com.narrai.app.presentation.editor.model

import androidx.compose.ui.graphics.Color

enum class CanvasTheme(
    val label: String,
    val backgroundColor: Color,
    val patternColor: Color,
    val pattern: PatternType
) {
    GRID_BEIGE("Grid Beige",   Color(0xFFF0EDE8), Color(0xFFDDD8D0), PatternType.GRID),
    GRID_WHITE("Grid White",   Color(0xFFFFFFFF), Color(0xFFE0E0E0), PatternType.GRID),
    LINED_BEIGE("Lined Beige", Color(0xFFF9F6F1), Color(0xFFD6CFC6), PatternType.LINED),
    LINED_BLUE("Lined Blue",   Color(0xFFF0F4FF), Color(0xFFC0CCEE), PatternType.LINED),
    BLANK_WHITE("Blank White", Color(0xFFFFFFFF), Color.Transparent,  PatternType.BLANK),
    BLANK_DARK("Dark Mode",    Color(0xFF1E1E1E), Color(0xFF333333),  PatternType.BLANK),
    GRID_DARK("Dark Grid",     Color(0xFF1A1A2E), Color(0xFF2A2A4A),  PatternType.GRID),
    PASTEL_PINK("Pastel Pink", Color(0xFFFFF0F3), Color(0xFFFFCDD5),  PatternType.GRID),
    PASTEL_GREEN("Pastel Green",Color(0xFFF0FFF4),Color(0xFFC3E6CB),  PatternType.LINED),
}

enum class PatternType { GRID, LINED, BLANK }
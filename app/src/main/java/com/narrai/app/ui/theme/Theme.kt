package com.narrai.app.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun NarrAITheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = PrimaryBlue,
            onPrimary = White,
            secondary = TextDark,
            background = White,
            surface = White,
            onBackground = TextDark,
            onSurface = TextDark
        ),
        typography = Typography(),
        content = content
    )
}
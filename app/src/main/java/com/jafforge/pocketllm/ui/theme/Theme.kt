package com.jafforge.pocketllm.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Forest80,
    secondary = Stone80,
    tertiary = Ocean80
)

@Composable
fun PocketLLMTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        shapes = PocketShapes,
        content = content
    )
}

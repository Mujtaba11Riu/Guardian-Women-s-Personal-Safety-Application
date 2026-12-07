package com.mujtaba.guardian.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = GuardianGreen,
    onPrimary = GuardianNavy,
    background = GuardianNavy,
    onBackground = Color.White,
    surface = GuardianCard,
    onSurface = Color.White,
    error = SosRed
)

@Composable
fun GuardianTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = Typography,
        content = content
    )
}
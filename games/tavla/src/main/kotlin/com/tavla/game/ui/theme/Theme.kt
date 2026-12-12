package com.tavla.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WalnutTavlaColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = Color(0xFF1D1300),
    primaryContainer = CabinWoodContainer,
    onPrimaryContainer = Color(0xFFFAF3E8),
    secondary = Color(0xFFE0B684),
    onSecondary = Color(0xFF281506),
    tertiary = SkyBadge,
    background = WalnutDark,
    onBackground = Color(0xFFFAF3E8),
    surface = CabinWoodSurface,
    onSurface = Color(0xFFFAF3E8),
    surfaceVariant = CabinWoodContainer,
    onSurfaceVariant = MutedCream
)

@Composable
fun TavlaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WalnutTavlaColorScheme,
        typography = Typography,
        content = content
    )
}

package com.dirtyseven.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CabinFeltColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = Color(0xFF1B1400),
    primaryContainer = CabinCardContainer,
    onPrimaryContainer = Color(0xFFF3F7F5),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF00251A),
    tertiary = SkyBadge,
    background = FeltDark,
    onBackground = Color(0xFFF1F5F2),
    surface = CabinSurface,
    onSurface = Color(0xFFF1F5F2),
    surfaceVariant = CabinCardContainer,
    onSurfaceVariant = Color(0xFFBFD4CA)
)

@Composable
fun DirtySevenTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CabinFeltColorScheme,
        typography = Typography,
        content = content
    )
}

package com.minesweeper.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF475569),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF1E293B),
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFF1F5F9),
    background = Color(0xFF090D16),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF334155),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
)

@Immutable
data class BoardColors(
    val boardTrayBackground: Color,
    val boardTrayBorder: Color,
    val hiddenTileTop: Color,
    val hiddenTileBottom: Color,
    val hiddenTileHighlight: Color,
    val hiddenTileShadow: Color,
    val revealedTileEven: Color,
    val revealedTileOdd: Color,
    val revealedTileBorder: Color,
    val explodedTile: Color,
    val explodedGlow: Color,
    val flagColor: Color,
    val flagPoleColor: Color,
    val mineColor: Color,
    val mineHighlight: Color,
    val wrongFlagBackground: Color,
    val hudCounterBackground: Color,
    val hudCounterBorder: Color,
    val wonBannerContainer: Color,
    val wonBannerBorder: Color,
    val wonBannerContent: Color,
    val numberColors: List<Color>,
)

private val LightBoardColors = BoardColors(
    boardTrayBackground = Color(0xFFE2E8F0),
    boardTrayBorder = Color(0xFFCBD5E1),
    hiddenTileTop = Color(0xFFFFFFFF),
    hiddenTileBottom = Color(0xFFD5DEE9),
    hiddenTileHighlight = Color(0xFFFFFFFF),
    hiddenTileShadow = Color(0xFF94A3B8),
    revealedTileEven = Color(0xFFF8FAFC),
    revealedTileOdd = Color(0xFFF1F5F9),
    revealedTileBorder = Color(0xFFE2E8F0),
    explodedTile = Color(0xFFEF4444),
    explodedGlow = Color(0xFFFCA5A5),
    flagColor = Color(0xFFEF4444),
    flagPoleColor = Color(0xFF334155),
    mineColor = Color(0xFF1E293B),
    mineHighlight = Color(0xFF64748B),
    wrongFlagBackground = Color(0xFFFEE2E2),
    hudCounterBackground = Color(0xFF0F172A),
    hudCounterBorder = Color(0xFF334155),
    wonBannerContainer = Color(0xFFDCFCE7),
    wonBannerBorder = Color(0xFF86EFAC),
    wonBannerContent = Color(0xFF14532D),
    numberColors = listOf(
        Color(0xFF2563EB), // 1 - Blue
        Color(0xFF16A34A), // 2 - Green
        Color(0xFFDC2626), // 3 - Red
        Color(0xFF4F46E5), // 4 - Indigo
        Color(0xFF9F1239), // 5 - Rose/Crimson
        Color(0xFF0D9488), // 6 - Teal
        Color(0xFF1E293B), // 7 - Slate
        Color(0xFF64748B), // 8 - Gray
    ),
)

private val DarkBoardColors = BoardColors(
    boardTrayBackground = Color(0xFF0F172A),
    boardTrayBorder = Color(0xFF1E293B),
    hiddenTileTop = Color(0xFF3B4963),
    hiddenTileBottom = Color(0xFF283548),
    hiddenTileHighlight = Color(0xFF64748B),
    hiddenTileShadow = Color(0xFF0F172A),
    revealedTileEven = Color(0xFF162032),
    revealedTileOdd = Color(0xFF121B2B),
    revealedTileBorder = Color(0xFF1E293B),
    explodedTile = Color(0xFFDC2626),
    explodedGlow = Color(0xFFF87171),
    flagColor = Color(0xFFF87171),
    flagPoleColor = Color(0xFFCBD5E1),
    mineColor = Color(0xFFE2E8F0),
    mineHighlight = Color(0xFFFFFFFF),
    wrongFlagBackground = Color(0xFF450A0A),
    hudCounterBackground = Color(0xFF060A12),
    hudCounterBorder = Color(0xFF1E293B),
    wonBannerContainer = Color(0xFF052E16),
    wonBannerBorder = Color(0xFF166534),
    wonBannerContent = Color(0xFFBBF7D0),
    numberColors = listOf(
        Color(0xFF60A5FA), // 1 - Light Blue
        Color(0xFF4ADE80), // 2 - Light Green
        Color(0xFFF87171), // 3 - Light Red
        Color(0xFFA78BFA), // 4 - Violet
        Color(0xFFFB923C), // 5 - Orange
        Color(0xFF2DD4BF), // 6 - Teal
        Color(0xFFE2E8F0), // 7 - Light Slate
        Color(0xFF94A3B8), // 8 - Muted Slate
    ),
)

val LocalBoardColors = staticCompositionLocalOf { LightBoardColors }

@Composable
fun MinesweeperTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    val boardColors = if (darkTheme) DarkBoardColors else LightBoardColors

    CompositionLocalProvider(LocalBoardColors provides boardColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}

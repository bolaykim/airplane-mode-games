package com.minesweeper.app.game

import androidx.compose.runtime.Composable
import com.airplanemodegames.i18n.tr
import com.airplanemodegames.i18n.trText

enum class DifficultyPreset(
    val displayName: String,
    val rows: Int,
    val cols: Int,
    val mines: Int,
) {
    BEGINNER("Beginner", rows = 9, cols = 9, mines = 10),
    INTERMEDIATE("Intermediate", rows = 16, cols = 16, mines = 40),
    EXPERT("Expert", rows = 30, cols = 16, mines = 99),
    CUSTOM("Custom", rows = 12, cols = 12, mines = 24);

    val localizedName: String
        get() = when (this) {
            BEGINNER -> trText("Beginner", "Başlangıç", "Anfänger", "Débutant", "Principiante", "初级")
            INTERMEDIATE -> trText("Intermediate", "Orta", "Fortgeschritten", "Intermédiaire", "Intermedio", "中级")
            EXPERT -> trText("Expert", "Uzman", "Experte", "Expert", "Experto", "高级")
            CUSTOM -> trText("Custom", "Özel", "Eigene", "Personnalisé", "Personalizado", "自定义")
        }

    @Composable
    fun uiName(): String = when (this) {
        BEGINNER -> tr("Beginner", "Başlangıç", "Anfänger", "Débutant", "Principiante", "初级")
        INTERMEDIATE -> tr("Intermediate", "Orta", "Fortgeschritten", "Intermédiaire", "Intermedio", "中级")
        EXPERT -> tr("Expert", "Uzman", "Experte", "Expert", "Experto", "高级")
        CUSTOM -> tr("Custom", "Özel", "Eigene", "Personnalisé", "Personalizado", "自定义")
    }
}

data class GameConfig(
    val preset: DifficultyPreset,
    val rows: Int,
    val cols: Int,
    val mines: Int,
) {
    val totalCells: Int get() = rows * cols
    val safeCells: Int get() = totalCells - mines

    companion object {
        const val MIN_ROWS = 5
        const val MAX_ROWS = 30
        const val MIN_COLS = 5
        const val MAX_COLS = 24

        fun fromPreset(preset: DifficultyPreset): GameConfig = GameConfig(
            preset = preset,
            rows = preset.rows,
            cols = preset.cols,
            mines = preset.mines,
        )

        fun custom(rows: Int, cols: Int, mines: Int): GameConfig {
            val clampedRows = rows.coerceIn(MIN_ROWS, MAX_ROWS)
            val clampedCols = cols.coerceIn(MIN_COLS, MAX_COLS)
            val maxMines = maxMinesFor(clampedRows, clampedCols)
            val clampedMines = mines.coerceIn(1, maxMines)
            return GameConfig(
                preset = DifficultyPreset.CUSTOM,
                rows = clampedRows,
                cols = clampedCols,
                mines = clampedMines,
            )
        }

        fun maxMinesFor(rows: Int, cols: Int): Int = (rows * cols - 1).coerceAtLeast(1)
    }
}

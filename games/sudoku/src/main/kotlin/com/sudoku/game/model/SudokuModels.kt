package com.sudoku.game.model

import androidx.compose.runtime.Composable
import com.airplanemodegames.i18n.AppLanguage
import com.airplanemodegames.i18n.LanguageManager
import com.airplanemodegames.i18n.tr
import com.airplanemodegames.i18n.trText
import kotlinx.serialization.Serializable

@Serializable
enum class SudokuDifficulty(
    val label: String,
    val holesToDig: Int
) {
    EASY("Easy", holesToDig = 34),
    MEDIUM("Medium", holesToDig = 44),
    HARD("Hard", holesToDig = 52);

    val localizedLabel: String
        get() = localizedLabel(LanguageManager.current)

    fun localizedLabel(lang: AppLanguage): String = when (this) {
        EASY -> trText("Easy", "Kolay", "Leicht", "Facile", "Fácil", "简单", lang)
        MEDIUM -> trText("Medium", "Orta", "Mittel", "Moyen", "Medio", "中等", lang)
        HARD -> trText("Hard", "Zor", "Schwer", "Difficile", "Difícil", "困难", lang)
    }

    @Composable
    fun uiLabel(): String = when (this) {
        EASY -> tr("Easy", "Kolay", "Leicht", "Facile", "Fácil", "简单")
        MEDIUM -> tr("Medium", "Orta", "Mittel", "Moyen", "Medio", "中等")
        HARD -> tr("Hard", "Zor", "Schwer", "Difficile", "Difícil", "困难")
    }
}

private val DEFAULT_SUDOKU_BOT_NAMES = setOf(
    "Sudoku AI",
    "Sudoku YZ",
    "Sudoku-KI",
    "IA Sudoku",
    "数独 AI"
)

fun defaultSudokuBotName(lang: AppLanguage = LanguageManager.current): String =
    trText("Sudoku AI", "Sudoku YZ", "Sudoku-KI", "IA Sudoku", "IA Sudoku", "数独 AI", lang)

@Composable
fun uiSudokuBotName(rawName: String): String =
    if (rawName in DEFAULT_SUDOKU_BOT_NAMES) {
        tr("Sudoku AI", "Sudoku YZ", "Sudoku-KI", "IA Sudoku", "IA Sudoku", "数独 AI")
    } else {
        rawName
    }

data class SoloSudokuCell(
    val row: Int,
    val col: Int,
    val value: Int = 0,
    val isGiven: Boolean = false,
    val isError: Boolean = false,
    val notes: Set<Int> = emptySet()
)

data class SoloSudokuState(
    val difficulty: SudokuDifficulty,
    val board: List<List<SoloSudokuCell>>,
    val solution: List<List<Int>>,
    val selectedRow: Int? = null,
    val selectedCol: Int? = null,
    val notesMode: Boolean = false,
    val mistakes: Int = 0,
    val hintsRemaining: Int = 3,
    val elapsedSeconds: Int = 0,
    val isCompleted: Boolean = false,
    val canUndo: Boolean = false
) {
    fun remainingCountForDigit(digit: Int): Int {
        val placedCorrectOrUnchecked = board.sumOf { row ->
            row.count { it.value == digit && !it.isError }
        }
        return (9 - placedCorrectOrUnchecked).coerceAtLeast(0)
    }
}

@Serializable
enum class DuelSeatType {
    HOST_HUMAN,
    LOCAL_HUMAN,
    BLUETOOTH_HUMAN,
    BOT
}

@Serializable
data class DuelLobbySeat(
    val seatIndex: Int,
    val name: String,
    val seatType: DuelSeatType
)

@Serializable
data class PublicDuelCell(
    val row: Int,
    val col: Int,
    val value: Int = 0,
    val isGiven: Boolean = false,
    val placedBySeat: Int? = null
)

@Serializable
data class PublicDuelPlayer(
    val seatIndex: Int,
    val name: String,
    val score: Int,
    val isBot: Boolean,
    val isCurrentTurn: Boolean
)

@Serializable
data class SudokuDuelView(
    val difficulty: SudokuDifficulty,
    val mySeatIndex: Int,
    val currentTurnSeat: Int,
    val isPassAndPlay: Boolean,
    val bonusTurnActive: Boolean,
    val emptyCellsRemaining: Int,
    val lastMoveRow: Int? = null,
    val lastMoveCol: Int? = null,
    val lastMoveWasWrong: Boolean = false,
    val lastWrongDigit: Int? = null,
    val winnerSeat: Int? = null, // 0, 1, or -1 for tie
    val players: List<PublicDuelPlayer>,
    val board: List<List<PublicDuelCell>>
) {
    fun remainingCountForDigit(digit: Int): Int {
        val count = board.sumOf { row -> row.count { it.value == digit } }
        return (9 - count).coerceAtLeast(0)
    }
}

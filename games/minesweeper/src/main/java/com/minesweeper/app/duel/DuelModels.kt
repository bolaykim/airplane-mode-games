package com.minesweeper.app.duel

import kotlinx.serialization.Serializable

@Serializable
enum class DuelBoardSize(
    val label: String,
    val rows: Int,
    val cols: Int,
    val totalMines: Int
) {
    SMALL("9×9", rows = 9, cols = 9, totalMines = 15),
    MEDIUM("12×12", rows = 12, cols = 12, totalMines = 31),
    LARGE("16×16", rows = 16, cols = 16, totalMines = 51);

    val targetMinesToWin: Int get() = (totalMines / 2) + 1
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
    val isRevealed: Boolean = false,
    val adjacentMines: Int = 0,
    val capturedBySeat: Int? = null,
    val isUnclaimedEndMine: Boolean = false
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
data class DuelGameView(
    val boardSize: DuelBoardSize,
    val rows: Int,
    val cols: Int,
    val totalMines: Int,
    val targetScore: Int,
    val remainingUnfoundMines: Int,
    val mySeatIndex: Int,
    val currentTurnSeat: Int,
    val isPassAndPlay: Boolean,
    val bonusTurnActive: Boolean,
    val lastMoveRow: Int? = null,
    val lastMoveCol: Int? = null,
    val winnerSeat: Int? = null,
    val players: List<PublicDuelPlayer>,
    val board: List<List<PublicDuelCell>>
)

package com.minesweeper.app.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MinesweeperEngineTest {

    @Test
    fun createNewGame_initializesEmptyBoard() {
        val config = GameConfig.fromPreset(DifficultyPreset.BEGINNER)
        val state = MinesweeperEngine.createNewGame(config)

        assertEquals(GameStatus.READY, state.status)
        assertEquals(9, state.board.size)
        assertEquals(9, state.board.first().size)
        assertEquals(10, state.remainingMines)
        assertFalse(state.minesPlaced)
    }

    @Test
    fun firstTap_isAlwaysSafeAndPlacesExactMines() {
        val config = GameConfig.fromPreset(DifficultyPreset.BEGINNER)
        val initial = MinesweeperEngine.createNewGame(config)
        val afterTap = MinesweeperEngine.revealCell(initial, 4, 4, Random(42))

        assertEquals(GameStatus.PLAYING, afterTap.status)
        assertTrue(afterTap.minesPlaced)
        assertFalse(afterTap.board[4][4].isMine)
        assertTrue(afterTap.board[4][4].isRevealed)

        val totalMines = afterTap.board.flatten().count { it.isMine }
        assertEquals(config.mines, totalMines)
    }

    @Test
    fun toggleFlag_updatesFlagCountAndBlocksReveal() {
        val config = GameConfig.fromPreset(DifficultyPreset.BEGINNER)
        val initial = MinesweeperEngine.createNewGame(config)
        val flagged = MinesweeperEngine.toggleFlag(initial, 0, 0)

        assertTrue(flagged.board[0][0].isFlagged)
        assertEquals(1, flagged.flagsPlaced)
        assertEquals(9, flagged.remainingMines)

        val attemptReveal = MinesweeperEngine.revealCell(flagged, 0, 0, Random(1))
        assertFalse(attemptReveal.board[0][0].isRevealed)
        assertEquals(GameStatus.READY, attemptReveal.status)

        val unflagged = MinesweeperEngine.toggleFlag(flagged, 0, 0)
        assertFalse(unflagged.board[0][0].isFlagged)
        assertEquals(0, unflagged.flagsPlaced)
    }

    @Test
    fun revealingAllSafeCells_winsGameAndAutoFlagsMines() {
        val config = GameConfig.custom(rows = 5, cols = 5, mines = 3)
        var state = MinesweeperEngine.createNewGame(config)
        state = MinesweeperEngine.revealCell(state, 0, 0, Random(7))

        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                val cell = state.board[r][c]
                if (!cell.isMine && !cell.isRevealed) {
                    state = MinesweeperEngine.revealCell(state, r, c, Random(7))
                }
            }
        }

        assertEquals(GameStatus.WON, state.status)
        assertEquals(config.mines, state.flagsPlaced)
        assertEquals(0, state.remainingMines)
        assertTrue(state.board.flatten().filter { it.isMine }.all { it.isFlagged })
    }

    @Test
    fun revealingMine_losesGameAndMarksExploded() {
        val config = GameConfig.custom(rows = 5, cols = 5, mines = 3)
        var state = MinesweeperEngine.createNewGame(config)
        state = MinesweeperEngine.revealCell(state, 0, 0, Random(123))

        val mine = state.board.flatten().first { it.isMine }
        val lostState = MinesweeperEngine.revealCell(state, mine.row, mine.col, Random(123))

        assertEquals(GameStatus.LOST, lostState.status)
        assertTrue(lostState.board[mine.row][mine.col].isExploded)
        assertTrue(lostState.board.flatten().filter { it.isMine }.all { it.isRevealed })
    }

    @Test
    fun customConfig_clampsOutOfRangeValues() {
        val config = GameConfig.custom(rows = 100, cols = 2, mines = 5000)
        assertEquals(GameConfig.MAX_ROWS, config.rows)
        assertEquals(GameConfig.MIN_COLS, config.cols)
        assertEquals(config.rows * config.cols - 1, config.mines)
    }
}

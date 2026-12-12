package com.minesweeper.app.duel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MineHunterEngineTest {

    private val seats = listOf(
        DuelLobbySeat(0, "Alice", DuelSeatType.LOCAL_HUMAN),
        DuelLobbySeat(1, "Bob", DuelSeatType.LOCAL_HUMAN)
    )

    @Test
    fun openingTap_revealsSafeCascadeAndPassesTurn() {
        val engine = MineHunterEngine()
        engine.startNewMatch(DuelBoardSize.SMALL, seats, passAndPlay = true, startingSeat = 0)

        val moved = engine.tapCell(seatIndex = 0, row = 4, col = 4, random = Random(42))
        assertTrue(moved)

        val view = engine.buildViewForSeat(0)
        assertTrue(view.board[4][4].isRevealed)
        assertNull(view.board[4][4].capturedBySeat)
        assertEquals(1, view.currentTurnSeat)
        assertFalse(view.bonusTurnActive)
    }

    @Test
    fun findingMine_awardsPointAndGrantsExtraTurn() {
        val engine = MineHunterEngine()
        engine.startNewMatch(DuelBoardSize.SMALL, seats, passAndPlay = true, startingSeat = 0)

        // Player 0 opens center (safe, passes turn to Player 1)
        engine.tapCell(seatIndex = 0, row = 4, col = 4, random = Random(99))
        assertEquals(1, engine.currentTurnSeat)

        // Find an unrevealed cell that is a mine using bot or scanning until one scores
        var captured = false
        for (r in 0 until DuelBoardSize.SMALL.rows) {
            for (c in 0 until DuelBoardSize.SMALL.cols) {
                val viewBefore = engine.buildViewForSeat(0)
                if (!viewBefore.board[r][c].isRevealed) {
                    val active = engine.currentTurnSeat
                    val prevScore = viewBefore.players[active].score
                    engine.tapCell(active, r, c, random = Random(99))
                    val viewAfter = engine.buildViewForSeat(0)
                    if (viewAfter.players[active].score == prevScore + 1) {
                        // Captured a mine! Same player must keep the turn!
                        assertEquals(active, viewAfter.currentTurnSeat)
                        assertTrue(viewAfter.bonusTurnActive)
                        assertEquals(active, viewAfter.board[r][c].capturedBySeat)
                        captured = true
                        break
                    }
                }
            }
            if (captured) break
        }
        assertTrue(captured)
    }

    @Test
    fun reachingMajorityOfMines_winsMatchImmediately() {
        val engine = MineHunterEngine()
        engine.startNewMatch(DuelBoardSize.SMALL, seats, passAndPlay = true, startingSeat = 0)

        var safety = 0
        while (engine.winnerSeat == null && safety < 200) {
            val active = engine.currentTurnSeat
            val pick = engine.chooseSmartBotMove(Random(safety)) ?: break
            engine.tapCell(active, pick.first, pick.second, Random(123))
            safety++
        }

        assertNotNull(engine.winnerSeat)
        val finalView = engine.buildViewForSeat(0)
        val winnerScore = finalView.players[engine.winnerSeat!!].score
        assertTrue(winnerScore >= DuelBoardSize.SMALL.targetMinesToWin)
    }
}

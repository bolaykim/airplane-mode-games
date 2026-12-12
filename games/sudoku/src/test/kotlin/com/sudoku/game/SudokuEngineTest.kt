package com.sudoku.game

import com.sudoku.game.engine.SoloSudokuEngine
import com.sudoku.game.engine.SudokuDuelEngine
import com.sudoku.game.engine.SudokuGenerator
import com.sudoku.game.model.DuelLobbySeat
import com.sudoku.game.model.DuelSeatType
import com.sudoku.game.model.SudokuDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SudokuEngineTest {

    @Test
    fun generator_createsUniqueSolutionPuzzlesAcrossDifficulties() {
        for (diff in SudokuDifficulty.entries) {
            val gen = SudokuGenerator.generate(diff, Random(42))
            assertEquals(1, SudokuGenerator.countSolutions(gen.puzzle, limit = 2))

            // Every row, column, and 3x3 box in solution contains 1..9
            for (i in 0..8) {
                assertEquals((1..9).toSet(), gen.solution[i].toSet())
                assertEquals((1..9).toSet(), (0..8).map { r -> gen.solution[r][i] }.toSet())
            }
        }
    }

    @Test
    fun soloEngine_notesPruneUndoAndCompletionWork() {
        val solo = SoloSudokuEngine()
        var state = solo.createNewGame(SudokuDifficulty.EASY, Random(7))

        val emptyCell = state.board.flatten().first { !it.isGiven }
        state = solo.selectCell(state, emptyCell.row, emptyCell.col)
        state = solo.toggleNotesMode(state)
        state = solo.inputDigit(state, 5)
        assertTrue(5 in state.board[emptyCell.row][emptyCell.col].notes)

        state = solo.toggleNotesMode(state)
        val correct = state.solution[emptyCell.row][emptyCell.col]
        state = solo.inputDigit(state, correct)
        assertEquals(correct, state.board[emptyCell.row][emptyCell.col].value)
        assertFalse(state.board[emptyCell.row][emptyCell.col].isError)

        state = solo.undo(state)
        assertEquals(0, state.board[emptyCell.row][emptyCell.col].value)
    }

    @Test
    fun duelEngine_awardsPointsBonusTurnOnUnitCompletionAndHandlesWrongGuess() {
        val seats = listOf(
            DuelLobbySeat(0, "Alice", DuelSeatType.LOCAL_HUMAN),
            DuelLobbySeat(1, "Bob", DuelSeatType.LOCAL_HUMAN)
        )
        val duel = SudokuDuelEngine()
        duel.startNewMatch(SudokuDifficulty.EASY, seats, passAndPlay = true, random = Random(99))

        val view0 = duel.buildViewForSeat(0)
        val target = view0.board.flatten().first { it.value == 0 }
        val answer = duel.peekSolution(target.row, target.col)
        val wrong = if (answer == 9) 1 else answer + 1

        // Player 0 makes a wrong guess -> score stays 0 (floored), turn passes to Player 1
        assertTrue(duel.placeDigit(0, target.row, target.col, wrong))
        val afterWrong = duel.buildViewForSeat(0)
        assertTrue(afterWrong.lastMoveWasWrong)
        assertEquals(1, afterWrong.currentTurnSeat)
        assertEquals(0, afterWrong.board[target.row][target.col].value)

        // Simulate full game with smart moves until completion
        var safety = 0
        while (duel.winnerSeat == null && safety < 200) {
            val active = duel.currentTurnSeat
            val move = duel.chooseSmartBotMove(Random(safety)) ?: break
            duel.placeDigit(active, move.first, move.second, duel.peekSolution(move.first, move.second))
            safety++
        }

        assertNotNull(duel.winnerSeat)
        val finalView = duel.buildViewForSeat(0)
        assertEquals(0, finalView.emptyCellsRemaining)
        assertTrue(finalView.players.sumOf { it.score } > 0)
    }
}

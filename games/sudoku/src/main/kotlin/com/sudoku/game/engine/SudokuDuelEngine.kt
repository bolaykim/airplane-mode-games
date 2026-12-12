package com.sudoku.game.engine

import com.sudoku.game.model.DuelLobbySeat
import com.sudoku.game.model.DuelSeatType
import com.sudoku.game.model.PublicDuelCell
import com.sudoku.game.model.PublicDuelPlayer
import com.sudoku.game.model.SudokuDifficulty
import com.sudoku.game.model.SudokuDuelView
import com.sudoku.game.model.defaultSudokuBotName
import kotlin.random.Random

class SudokuDuelEngine {

    private data class InternalDuelCell(
        val row: Int,
        val col: Int,
        var value: Int = 0,
        val isGiven: Boolean = false,
        var placedBySeat: Int? = null
    )

    var difficulty: SudokuDifficulty = SudokuDifficulty.MEDIUM
        private set
    var seats: List<DuelLobbySeat> = emptyList()
        private set
    var isPassAndPlay: Boolean = false
        private set

    private var grid: Array<Array<InternalDuelCell>> = emptyArray()
    private var solution: Array<IntArray> = emptyArray()
    private val scores = IntArray(2)

    var currentTurnSeat: Int = 0
        private set
    var bonusTurnActive: Boolean = false
        private set
    var lastMoveRow: Int? = null
        private set
    var lastMoveCol: Int? = null
        private set
    var lastMoveWasWrong: Boolean = false
        private set
    var lastWrongDigit: Int? = null
        private set
    var winnerSeat: Int? = null
        private set

    fun startNewMatch(
        diff: SudokuDifficulty,
        matchSeats: List<DuelLobbySeat>,
        passAndPlay: Boolean,
        startingSeat: Int = 0,
        random: Random = Random.Default
    ) {
        val generated = SudokuGenerator.generate(diff, random)
        startFromGenerated(diff, generated, matchSeats, passAndPlay, startingSeat)
    }

    internal fun startFromGenerated(
        diff: SudokuDifficulty,
        generated: GeneratedSudoku,
        matchSeats: List<DuelLobbySeat>,
        passAndPlay: Boolean,
        startingSeat: Int = 0
    ) {
        difficulty = diff
        seats = matchSeats
        isPassAndPlay = passAndPlay
        solution = generated.solution
        scores[0] = 0
        scores[1] = 0
        currentTurnSeat = startingSeat.coerceIn(0, 1)
        bonusTurnActive = false
        lastMoveRow = null
        lastMoveCol = null
        lastMoveWasWrong = false
        lastWrongDigit = null
        winnerSeat = null

        grid = Array(9) { r ->
            Array(9) { c ->
                val v = generated.puzzle[r][c]
                InternalDuelCell(
                    row = r,
                    col = c,
                    value = v,
                    isGiven = v != 0
                )
            }
        }
    }

    fun replaceSeatWithBot(seatIndex: Int, botName: String = defaultSudokuBotName()) {
        if (seatIndex !in seats.indices) return
        seats = seats.mapIndexed { idx, s ->
            if (idx == seatIndex) s.copy(name = botName, seatType = DuelSeatType.BOT) else s
        }
    }

    internal fun peekSolution(row: Int, col: Int): Int = solution[row][col]

    fun placeDigit(seatIndex: Int, row: Int, col: Int, digit: Int): Boolean {
        if (winnerSeat != null) return false
        if (seatIndex != currentTurnSeat) return false
        if (row !in 0..8 || col !in 0..8 || digit !in 1..9) return false

        val cell = grid[row][col]
        if (cell.value != 0) return false

        lastMoveRow = row
        lastMoveCol = col

        if (solution[row][col] == digit) {
            cell.value = digit
            cell.placedBySeat = seatIndex
            lastMoveWasWrong = false
            lastWrongDigit = null

            val completedUnits = countCompletedUnitsAt(row, col)
            scores[seatIndex] += 10 + (completedUnits * 15)

            if (countEmptyCells() == 0) {
                bonusTurnActive = false
                winnerSeat = when {
                    scores[0] > scores[1] -> 0
                    scores[1] > scores[0] -> 1
                    else -> -1
                }
            } else if (completedUnits > 0) {
                // Completing a Row, Column, or 3x3 Box grants an immediate Bonus Turn!
                bonusTurnActive = true
            } else {
                bonusTurnActive = false
                currentTurnSeat = 1 - seatIndex
            }
            return true
        } else {
            // Wrong guess deducts 5 pts (floored at 0) and passes turn
            scores[seatIndex] = (scores[seatIndex] - 5).coerceAtLeast(0)
            lastMoveWasWrong = true
            lastWrongDigit = digit
            bonusTurnActive = false
            currentTurnSeat = 1 - seatIndex
            return true
        }
    }

    fun chooseSmartBotMove(random: Random = Random.Default): Triple<Int, Int, Int>? {
        if (winnerSeat != null) return null

        val empties = mutableListOf<Triple<Int, Int, List<Int>>>()
        for (r in 0..8) {
            for (c in 0..8) {
                if (grid[r][c].value == 0) {
                    val cands = legalCandidatesAt(r, c)
                    empties.add(Triple(r, c, cands))
                }
            }
        }
        if (empties.isEmpty()) return null

        // Prefer cells with fewest candidates (like a human scanning for singles!)
        val sorted = empties.sortedBy { it.third.size }
        val chosen = sorted.take(3).random(random)
        val (r, c, cands) = chosen
        val trueAnswer = solution[r][c]

        // 88% accurate when deducing, slight chance of human-like slip on ambiguous cells
        val pickedDigit = if (cands.size == 1 || random.nextFloat() < 0.88f) {
            trueAnswer
        } else {
            cands.filter { it != trueAnswer }.randomOrNull(random) ?: trueAnswer
        }
        return Triple(r, c, pickedDigit)
    }

    fun buildViewForSeat(viewerSeat: Int): SudokuDuelView {
        val publicPlayers = seats.mapIndexed { idx, seat ->
            PublicDuelPlayer(
                seatIndex = idx,
                name = seat.name,
                score = scores[idx],
                isBot = seat.seatType == DuelSeatType.BOT,
                isCurrentTurn = winnerSeat == null && currentTurnSeat == idx
            )
        }

        val publicBoard = List(9) { r ->
            List(9) { c ->
                val cell = grid[r][c]
                PublicDuelCell(
                    row = r,
                    col = c,
                    value = cell.value,
                    isGiven = cell.isGiven,
                    placedBySeat = cell.placedBySeat
                )
            }
        }

        return SudokuDuelView(
            difficulty = difficulty,
            mySeatIndex = viewerSeat,
            currentTurnSeat = currentTurnSeat,
            isPassAndPlay = isPassAndPlay,
            bonusTurnActive = bonusTurnActive,
            emptyCellsRemaining = countEmptyCells(),
            lastMoveRow = lastMoveRow,
            lastMoveCol = lastMoveCol,
            lastMoveWasWrong = lastMoveWasWrong,
            lastWrongDigit = lastWrongDigit,
            winnerSeat = winnerSeat,
            players = publicPlayers,
            board = publicBoard
        )
    }

    private fun countCompletedUnitsAt(row: Int, col: Int): Int {
        var units = 0
        if ((0..8).all { c -> grid[row][c].value != 0 }) units++
        if ((0..8).all { r -> grid[r][col].value != 0 }) units++

        val br = (row / 3) * 3
        val bc = (col / 3) * 3
        var boxFull = true
        for (r in br until br + 3) {
            for (c in bc until bc + 3) {
                if (grid[r][c].value == 0) boxFull = false
            }
        }
        if (boxFull) units++
        return units
    }

    private fun legalCandidatesAt(row: Int, col: Int): List<Int> {
        val used = BooleanArray(10)
        for (i in 0..8) {
            used[grid[row][i].value] = true
            used[grid[i][col].value] = true
        }
        val br = (row / 3) * 3
        val bc = (col / 3) * 3
        for (r in br until br + 3) {
            for (c in bc until bc + 3) {
                used[grid[r][c].value] = true
            }
        }
        return (1..9).filter { !used[it] }
    }

    private fun countEmptyCells(): Int {
        var count = 0
        for (r in 0..8) {
            for (c in 0..8) {
                if (grid[r][c].value == 0) count++
            }
        }
        return count
    }
}

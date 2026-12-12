package com.sudoku.game.engine

import com.sudoku.game.model.SoloSudokuCell
import com.sudoku.game.model.SoloSudokuState
import com.sudoku.game.model.SudokuDifficulty
import kotlin.random.Random

class SoloSudokuEngine {

    private val undoStack = ArrayDeque<List<List<SoloSudokuCell>>>()

    fun createNewGame(
        difficulty: SudokuDifficulty,
        random: Random = Random.Default
    ): SoloSudokuState {
        undoStack.clear()
        val generated = SudokuGenerator.generate(difficulty, random)
        val cells = List(9) { r ->
            List(9) { c ->
                val v = generated.puzzle[r][c]
                SoloSudokuCell(
                    row = r,
                    col = c,
                    value = v,
                    isGiven = v != 0
                )
            }
        }
        val solutionList = List(9) { r -> generated.solution[r].toList() }
        return SoloSudokuState(
            difficulty = difficulty,
            board = cells,
            solution = solutionList
        )
    }

    fun selectCell(state: SoloSudokuState, row: Int, col: Int): SoloSudokuState {
        if (row !in 0..8 || col !in 0..8) return state
        return state.copy(selectedRow = row, selectedCol = col)
    }

    fun toggleNotesMode(state: SoloSudokuState): SoloSudokuState =
        state.copy(notesMode = !state.notesMode)

    fun inputDigit(state: SoloSudokuState, digit: Int): SoloSudokuState {
        if (state.isCompleted || digit !in 1..9) return state
        val r = state.selectedRow ?: return state
        val c = state.selectedCol ?: return state
        val current = state.board[r][c]
        if (current.isGiven) return state

        pushUndo(state.board)

        if (state.notesMode) {
            if (current.value != 0) return state
            val updatedNotes = if (digit in current.notes) current.notes - digit else current.notes + digit
            val nextBoard = state.board.mapIndexed { ri, rowCells ->
                if (ri != r) rowCells else rowCells.mapIndexed { ci, cell ->
                    if (ci != c) cell else cell.copy(notes = updatedNotes)
                }
            }
            return state.copy(board = nextBoard, canUndo = undoStack.isNotEmpty())
        }

        // Toggle off if tapping the exact same already-entered value
        if (current.value == digit) {
            return eraseSelected(state, pushToHistory = false)
        }

        val isCorrect = state.solution[r][c] == digit
        val nextMistakes = if (!isCorrect) state.mistakes + 1 else state.mistakes

        val nextBoard = state.board.mapIndexed { ri, rowCells ->
            rowCells.mapIndexed { ci, cell ->
                when {
                    ri == r && ci == c -> cell.copy(
                        value = digit,
                        isError = !isCorrect,
                        notes = emptySet()
                    )
                    isCorrect && sharesPeerUnit(r, c, ri, ci) && digit in cell.notes -> cell.copy(
                        notes = cell.notes - digit
                    )
                    else -> cell
                }
            }
        }

        val won = checkCompleted(nextBoard, state.solution)
        return state.copy(
            board = nextBoard,
            mistakes = nextMistakes,
            isCompleted = won,
            canUndo = undoStack.isNotEmpty()
        )
    }

    fun eraseSelected(state: SoloSudokuState, pushToHistory: Boolean = true): SoloSudokuState {
        if (state.isCompleted) return state
        val r = state.selectedRow ?: return state
        val c = state.selectedCol ?: return state
        val current = state.board[r][c]
        if (current.isGiven || (current.value == 0 && current.notes.isEmpty())) return state

        if (pushToHistory) pushUndo(state.board)

        val nextBoard = state.board.mapIndexed { ri, rowCells ->
            if (ri != r) rowCells else rowCells.mapIndexed { ci, cell ->
                if (ci != c) cell else cell.copy(value = 0, isError = false, notes = emptySet())
            }
        }
        return state.copy(board = nextBoard, canUndo = undoStack.isNotEmpty())
    }

    fun applyHint(state: SoloSudokuState, random: Random = Random.Default): SoloSudokuState {
        if (state.isCompleted || state.hintsRemaining <= 0) return state

        val selectedTarget = if (state.selectedRow != null && state.selectedCol != null) {
            val cell = state.board[state.selectedRow][state.selectedCol]
            if (!cell.isGiven && cell.value != state.solution[state.selectedRow][state.selectedCol]) {
                state.selectedRow to state.selectedCol
            } else null
        } else null

        val target = selectedTarget ?: buildList {
            for (r in 0..8) {
                for (c in 0..8) {
                    val cell = state.board[r][c]
                    if (!cell.isGiven && cell.value != state.solution[r][c]) add(r to c)
                }
            }
        }.randomOrNull(random) ?: return state

        pushUndo(state.board)
        val (tr, tc) = target
        val answer = state.solution[tr][tc]

        val nextBoard = state.board.mapIndexed { ri, rowCells ->
            rowCells.mapIndexed { ci, cell ->
                when {
                    ri == tr && ci == tc -> cell.copy(
                        value = answer,
                        isGiven = true,
                        isError = false,
                        notes = emptySet()
                    )
                    sharesPeerUnit(tr, tc, ri, ci) && answer in cell.notes -> cell.copy(
                        notes = cell.notes - answer
                    )
                    else -> cell
                }
            }
        }

        val won = checkCompleted(nextBoard, state.solution)
        return state.copy(
            board = nextBoard,
            selectedRow = tr,
            selectedCol = tc,
            hintsRemaining = state.hintsRemaining - 1,
            isCompleted = won,
            canUndo = undoStack.isNotEmpty()
        )
    }

    fun undo(state: SoloSudokuState): SoloSudokuState {
        if (state.isCompleted || undoStack.isEmpty()) return state
        val prev = undoStack.removeLast()
        return state.copy(board = prev, canUndo = undoStack.isNotEmpty())
    }

    private fun pushUndo(board: List<List<SoloSudokuCell>>) {
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(board)
    }

    private fun sharesPeerUnit(r1: Int, c1: Int, r2: Int, c2: Int): Boolean =
        r1 == r2 || c1 == c2 || ((r1 / 3 == r2 / 3) && (c1 / 3 == c2 / 3))

    private fun checkCompleted(board: List<List<SoloSudokuCell>>, solution: List<List<Int>>): Boolean {
        for (r in 0..8) {
            for (c in 0..8) {
                if (board[r][c].value != solution[r][c]) return false
            }
        }
        return true
    }
}

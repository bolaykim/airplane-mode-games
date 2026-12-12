package com.sudoku.game.engine

import com.sudoku.game.model.SudokuDifficulty
import kotlin.random.Random

data class GeneratedSudoku(
    val puzzle: Array<IntArray>,
    val solution: Array<IntArray>
)

object SudokuGenerator {

    fun generate(
        difficulty: SudokuDifficulty,
        random: Random = Random.Default
    ): GeneratedSudoku {
        val solution = Array(9) { IntArray(9) }
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)

        fillBoard(0, solution, rowMask, colMask, boxMask, random)

        val puzzle = Array(9) { r -> solution[r].clone() }
        val allPositions = (0 until 81).shuffled(random)
        var removed = 0

        for (pos in allPositions) {
            if (removed >= difficulty.holesToDig) break
            val r = pos / 9
            val c = pos % 9
            val backup = puzzle[r][c]
            if (backup == 0) continue

            puzzle[r][c] = 0
            if (countSolutions(puzzle, limit = 2) == 1) {
                removed++
            } else {
                puzzle[r][c] = backup
            }
        }

        return GeneratedSudoku(puzzle = puzzle, solution = solution)
    }

    fun countSolutions(board: Array<IntArray>, limit: Int = 2): Int {
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)
        val work = Array(9) { r -> board[r].clone() }

        for (r in 0..8) {
            for (c in 0..8) {
                val v = work[r][c]
                if (v != 0) {
                    val bit = 1 shl v
                    val b = (r / 3) * 3 + (c / 3)
                    if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                        return 0
                    }
                    rowMask[r] = rowMask[r] or bit
                    colMask[c] = colMask[c] or bit
                    boxMask[b] = boxMask[b] or bit
                }
            }
        }

        return solveCount(work, rowMask, colMask, boxMask, limit)
    }

    private fun solveCount(
        work: Array<IntArray>,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
        limit: Int
    ): Int {
        // Pick the empty cell with Minimum Remaining Values (MRV) for ultra-fast pruning
        var bestR = -1
        var bestC = -1
        var bestAvailableMask = 0
        var minChoices = 10

        for (r in 0..8) {
            for (c in 0..8) {
                if (work[r][c] == 0) {
                    val b = (r / 3) * 3 + (c / 3)
                    val used = rowMask[r] or colMask[c] or boxMask[b]
                    val avail = used.inv() and 0x3FE // bits 1..9
                    val count = Integer.bitCount(avail)
                    if (count == 0) return 0
                    if (count < minChoices) {
                        minChoices = count
                        bestR = r
                        bestC = c
                        bestAvailableMask = avail
                        if (count == 1) break
                    }
                }
            }
            if (minChoices == 1) break
        }

        if (bestR == -1) return 1 // All 81 cells filled!

        var solutions = 0
        val b = (bestR / 3) * 3 + (bestC / 3)
        var mask = bestAvailableMask
        while (mask != 0) {
            val bit = mask and -mask
            mask = mask xor bit
            val digit = Integer.numberOfTrailingZeros(bit)

            work[bestR][bestC] = digit
            rowMask[bestR] = rowMask[bestR] or bit
            colMask[bestC] = colMask[bestC] or bit
            boxMask[b] = boxMask[b] or bit

            solutions += solveCount(work, rowMask, colMask, boxMask, limit - solutions)

            work[bestR][bestC] = 0
            rowMask[bestR] = rowMask[bestR] xor bit
            colMask[bestC] = colMask[bestC] xor bit
            boxMask[b] = boxMask[b] xor bit

            if (solutions >= limit) return solutions
        }
        return solutions
    }

    private fun fillBoard(
        idx: Int,
        grid: Array<IntArray>,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
        random: Random
    ): Boolean {
        if (idx == 81) return true
        val r = idx / 9
        val c = idx % 9
        val b = (r / 3) * 3 + (c / 3)
        val used = rowMask[r] or colMask[c] or boxMask[b]

        val candidates = (1..9).filter { d -> (used and (1 shl d)) == 0 }.shuffled(random)
        for (d in candidates) {
            val bit = 1 shl d
            grid[r][c] = d
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit

            if (fillBoard(idx + 1, grid, rowMask, colMask, boxMask, random)) {
                return true
            }

            grid[r][c] = 0
            rowMask[r] = rowMask[r] xor bit
            colMask[c] = colMask[c] xor bit
            boxMask[b] = boxMask[b] xor bit
        }
        return false
    }
}

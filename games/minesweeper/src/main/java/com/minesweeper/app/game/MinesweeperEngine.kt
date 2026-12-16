package com.minesweeper.app.game

import kotlin.random.Random

enum class GameStatus {
    READY,
    PLAYING,
    WON,
    LOST,
}

data class Cell(
    val row: Int,
    val col: Int,
    val isMine: Boolean = false,
    val adjacentMines: Int = 0,
    val isRevealed: Boolean = false,
    val isFlagged: Boolean = false,
    val isExploded: Boolean = false,
)

data class GameState(
    val config: GameConfig,
    val board: List<List<Cell>>,
    val status: GameStatus = GameStatus.READY,
    val minesPlaced: Boolean = false,
    val flagsPlaced: Int = 0,
    val revealedCount: Int = 0,
    val elapsedSeconds: Int = 0,
    val flagMode: Boolean = false,
    val secondChanceUsed: Boolean = false,
) {
    val remainingMines: Int get() = config.mines - flagsPlaced
}

object MinesweeperEngine {

    private val neighborOffsets = listOf(
        -1 to -1, -1 to 0, -1 to 1,
        0 to -1,           0 to 1,
        1 to -1,  1 to 0,  1 to 1,
    )

    fun createNewGame(config: GameConfig, flagMode: Boolean = false): GameState {
        val board = List(config.rows) { row ->
            List(config.cols) { col ->
                Cell(row = row, col = col)
            }
        }
        return GameState(
            config = config,
            board = board,
            status = GameStatus.READY,
            minesPlaced = false,
            flagsPlaced = 0,
            revealedCount = 0,
            elapsedSeconds = 0,
            flagMode = flagMode,
        )
    }

    fun toggleFlag(state: GameState, row: Int, col: Int): GameState {
        if (state.status == GameStatus.WON || state.status == GameStatus.LOST) return state
        if (!inBounds(state.config, row, col)) return state

        val cell = state.board[row][col]
        if (cell.isRevealed) return state

        val newFlagged = !cell.isFlagged
        val updatedBoard = state.board.mapIndexed { r, rowCells ->
            if (r != row) rowCells else rowCells.mapIndexed { c, current ->
                if (c != col) current else current.copy(isFlagged = newFlagged)
            }
        }
        val delta = if (newFlagged) 1 else -1
        return state.copy(
            board = updatedBoard,
            flagsPlaced = state.flagsPlaced + delta,
        )
    }

    fun revealCell(
        state: GameState,
        row: Int,
        col: Int,
        random: Random = Random.Default,
    ): GameState {
        if (state.status == GameStatus.WON || state.status == GameStatus.LOST) return state
        if (!inBounds(state.config, row, col)) return state

        val currentCell = state.board[row][col]
        if (currentCell.isFlagged) return state

        // Chord reveal when tapping an already-revealed numbered cell
        if (currentCell.isRevealed) {
            return chordReveal(state, row, col)
        }

        val preparedState = if (!state.minesPlaced) {
            placeMines(state, safeRow = row, safeCol = col, random = random)
        } else {
            state
        }

        val targetCell = preparedState.board[row][col]
        if (targetCell.isMine) {
            return triggerLoss(preparedState, explodedCoords = setOf(row to col))
        }

        val mutableBoard = preparedState.board.map { it.toMutableList() }
        val newlyRevealed = floodReveal(mutableBoard, preparedState.config, row, col)
        val totalRevealed = preparedState.revealedCount + newlyRevealed

        return finalizeProgress(
            state = preparedState,
            mutableBoard = mutableBoard,
            totalRevealed = totalRevealed,
        )
    }

    /**
     * Rewarded "Second Chance": defuses & flags the exploded mine(s), hides other unflagged
     * mines again, and resumes play once per board.
     */
    fun reviveFromLoss(state: GameState): GameState {
        if (state.status != GameStatus.LOST || state.secondChanceUsed) return state
        val revivedBoard = state.board.map { rowCells ->
            rowCells.map { cell ->
                when {
                    cell.isExploded -> cell.copy(
                        isRevealed = false,
                        isExploded = false,
                        isFlagged = true,
                    )
                    cell.isMine && !cell.isFlagged -> cell.copy(
                        isRevealed = false,
                        isExploded = false,
                    )
                    else -> cell
                }
            }
        }
        val flagCount = revivedBoard.sumOf { row -> row.count { it.isFlagged } }
        return state.copy(
            board = revivedBoard,
            status = GameStatus.PLAYING,
            flagsPlaced = flagCount,
            secondChanceUsed = true,
        )
    }

    private fun chordReveal(state: GameState, row: Int, col: Int): GameState {
        val cell = state.board[row][col]
        if (!cell.isRevealed || cell.adjacentMines <= 0) return state

        val neighbors = neighborsOf(state.config, row, col)
        val flaggedNeighbors = neighbors.count { (r, c) -> state.board[r][c].isFlagged }
        if (flaggedNeighbors != cell.adjacentMines) return state

        val unflaggedHidden = neighbors.filter { (r, c) ->
            val neighbor = state.board[r][c]
            !neighbor.isRevealed && !neighbor.isFlagged
        }
        if (unflaggedHidden.isEmpty()) return state

        val hitMines = unflaggedHidden.filter { (r, c) -> state.board[r][c].isMine }.toSet()
        if (hitMines.isNotEmpty()) {
            return triggerLoss(state, explodedCoords = hitMines)
        }

        val mutableBoard = state.board.map { it.toMutableList() }
        var addedReveals = 0
        for ((r, c) in unflaggedHidden) {
            if (!mutableBoard[r][c].isRevealed) {
                addedReveals += floodReveal(mutableBoard, state.config, r, c)
            }
        }

        return finalizeProgress(
            state = state,
            mutableBoard = mutableBoard,
            totalRevealed = state.revealedCount + addedReveals,
        )
    }

    private fun placeMines(
        state: GameState,
        safeRow: Int,
        safeCol: Int,
        random: Random,
    ): GameState {
        val config = state.config
        val safeZone = buildSet {
            add(safeRow to safeCol)
            neighborsOf(config, safeRow, safeCol).forEach { add(it) }
        }

        val allCells = buildList(config.totalCells) {
            for (r in 0 until config.rows) {
                for (c in 0 until config.cols) {
                    add(r to c)
                }
            }
        }

        val outsideSafeZone = allCells.filterNot { it in safeZone }
        val candidates = if (outsideSafeZone.size >= config.mines) {
            outsideSafeZone
        } else {
            // Fall back to excluding only the first tapped cell on very dense custom boards
            allCells.filterNot { it == (safeRow to safeCol) }
        }

        val mineCoords = candidates.shuffled(random).take(config.mines).toSet()

        val boardWithMines = List(config.rows) { r ->
            List(config.cols) { c ->
                val isMine = (r to c) in mineCoords
                val existing = state.board[r][c]
                existing.copy(
                    isMine = isMine,
                    adjacentMines = if (isMine) {
                        0
                    } else {
                        neighborsOf(config, r, c).count { it in mineCoords }
                    },
                )
            }
        }

        return state.copy(
            board = boardWithMines,
            status = GameStatus.PLAYING,
            minesPlaced = true,
        )
    }

    private fun floodReveal(
        board: List<MutableList<Cell>>,
        config: GameConfig,
        startRow: Int,
        startCol: Int,
    ): Int {
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(startRow to startCol)
        var revealed = 0

        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            val cell = board[r][c]
            if (cell.isRevealed || cell.isFlagged || cell.isMine) continue

            board[r][c] = cell.copy(isRevealed = true)
            revealed++

            if (cell.adjacentMines == 0) {
                for ((nr, nc) in neighborsOf(config, r, c)) {
                    val neighbor = board[nr][nc]
                    if (!neighbor.isRevealed && !neighbor.isFlagged && !neighbor.isMine) {
                        queue.add(nr to nc)
                    }
                }
            }
        }
        return revealed
    }

    private fun finalizeProgress(
        state: GameState,
        mutableBoard: List<MutableList<Cell>>,
        totalRevealed: Int,
    ): GameState {
        if (totalRevealed >= state.config.safeCells) {
            var flagCount = state.flagsPlaced
            for (r in 0 until state.config.rows) {
                for (c in 0 until state.config.cols) {
                    val cell = mutableBoard[r][c]
                    if (cell.isMine && !cell.isFlagged) {
                        mutableBoard[r][c] = cell.copy(isFlagged = true)
                        flagCount++
                    }
                }
            }
            return state.copy(
                board = mutableBoard.map { it.toList() },
                status = GameStatus.WON,
                flagsPlaced = flagCount,
                revealedCount = totalRevealed,
            )
        }

        return state.copy(
            board = mutableBoard.map { it.toList() },
            status = GameStatus.PLAYING,
            revealedCount = totalRevealed,
        )
    }

    private fun triggerLoss(
        state: GameState,
        explodedCoords: Set<Pair<Int, Int>>,
    ): GameState {
        val revealedBoard = state.board.mapIndexed { r, rowCells ->
            rowCells.mapIndexed { c, cell ->
                val exploded = (r to c) in explodedCoords
                when {
                    exploded -> cell.copy(isRevealed = true, isExploded = true)
                    cell.isMine && !cell.isFlagged -> cell.copy(isRevealed = true)
                    else -> cell
                }
            }
        }
        return state.copy(
            board = revealedBoard,
            status = GameStatus.LOST,
        )
    }

    private fun inBounds(config: GameConfig, row: Int, col: Int): Boolean =
        row in 0 until config.rows && col in 0 until config.cols

    private fun neighborsOf(config: GameConfig, row: Int, col: Int): List<Pair<Int, Int>> =
        neighborOffsets.mapNotNull { (dr, dc) ->
            val nr = row + dr
            val nc = col + dc
            if (inBounds(config, nr, nc)) nr to nc else null
        }
}

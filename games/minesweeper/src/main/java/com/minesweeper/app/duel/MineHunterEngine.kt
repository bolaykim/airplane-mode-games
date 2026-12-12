package com.minesweeper.app.duel

import com.airplanemodegames.i18n.trText
import kotlin.random.Random

class MineHunterEngine {

    private data class InternalCell(
        val row: Int,
        val col: Int,
        var isMine: Boolean = false,
        var adjacentMines: Int = 0,
        var isRevealed: Boolean = false,
        var capturedBySeat: Int? = null
    )

    var boardSize: DuelBoardSize = DuelBoardSize.MEDIUM
        private set
    var seats: List<DuelLobbySeat> = emptyList()
        private set
    var isPassAndPlay: Boolean = false
        private set

    private var grid: Array<Array<InternalCell>> = emptyArray()
    private var minesPlaced: Boolean = false
    private val scores = IntArray(2)
    var currentTurnSeat: Int = 0
        private set
    var bonusTurnActive: Boolean = false
        private set
    var lastMoveRow: Int? = null
        private set
    var lastMoveCol: Int? = null
        private set
    var winnerSeat: Int? = null
        private set

    private val neighborOffsets = listOf(
        -1 to -1, -1 to 0, -1 to 1,
        0 to -1,           0 to 1,
        1 to -1,  1 to 0,  1 to 1
    )

    fun startNewMatch(
        size: DuelBoardSize,
        matchSeats: List<DuelLobbySeat>,
        passAndPlay: Boolean,
        startingSeat: Int = 0
    ) {
        boardSize = size
        seats = matchSeats
        isPassAndPlay = passAndPlay
        minesPlaced = false
        scores[0] = 0
        scores[1] = 0
        currentTurnSeat = startingSeat.coerceIn(0, 1)
        bonusTurnActive = false
        lastMoveRow = null
        lastMoveCol = null
        winnerSeat = null

        grid = Array(size.rows) { r ->
            Array(size.cols) { c ->
                InternalCell(row = r, col = c)
            }
        }
    }

    fun replaceSeatWithBot(
        seatIndex: Int,
        botName: String = trText("Tactical AI", "Taktik YZ", "Taktik-KI", "IA Tactique", "IA Táctica", "战术 AI")
    ) {
        if (seatIndex !in seats.indices) return
        seats = seats.mapIndexed { idx, s ->
            if (idx == seatIndex) s.copy(name = botName, seatType = DuelSeatType.BOT) else s
        }
    }

    fun tapCell(
        seatIndex: Int,
        row: Int,
        col: Int,
        random: Random = Random.Default
    ): Boolean {
        if (winnerSeat != null) return false
        if (seatIndex != currentTurnSeat) return false
        if (!inBounds(row, col)) return false

        val target = grid[row][col]
        if (target.isRevealed) return false

        if (!minesPlaced) {
            placeMinesWithSafeOpening(safeRow = row, safeCol = col, random = random)
        }

        lastMoveRow = row
        lastMoveCol = col

        if (target.isMine) {
            target.isRevealed = true
            target.capturedBySeat = seatIndex
            scores[seatIndex] += 1

            if (scores[seatIndex] >= boardSize.targetMinesToWin) {
                winnerSeat = seatIndex
                bonusTurnActive = false
                revealRemainingUnclaimedMines()
            } else {
                // Finding a mine grants an extra turn!
                bonusTurnActive = true
            }
            return true
        } else {
            floodRevealSafe(row, col)
            bonusTurnActive = false
            currentTurnSeat = 1 - seatIndex

            // Safety check if all mines are somehow already decided
            checkExhaustionWin()
            return true
        }
    }

    fun chooseSmartBotMove(random: Random = Random.Default): Pair<Int, Int>? {
        if (winnerSeat != null) return null
        val rows = boardSize.rows
        val cols = boardSize.cols

        if (!minesPlaced) {
            return (rows / 2) to (cols / 2)
        }

        // 1. Look for deterministic 100% certain hidden mines around revealed numbered cells!
        val certainMines = mutableSetOf<Pair<Int, Int>>()
        val certainSafe = mutableSetOf<Pair<Int, Int>>()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = grid[r][c]
                if (!cell.isRevealed || cell.isMine || cell.adjacentMines <= 0) continue

                val neighbors = neighborsOf(r, c)
                val capturedAround = neighbors.count { (nr, nc) ->
                    grid[nr][nc].isRevealed && grid[nr][nc].capturedBySeat != null
                }
                val hiddenAround = neighbors.filter { (nr, nc) -> !grid[nr][nc].isRevealed }
                val remainingMinesNeeded = cell.adjacentMines - capturedAround

                if (hiddenAround.isNotEmpty()) {
                    if (remainingMinesNeeded == hiddenAround.size) {
                        certainMines.addAll(hiddenAround)
                    } else if (remainingMinesNeeded == 0) {
                        certainSafe.addAll(hiddenAround)
                    }
                }
            }
        }

        // Bot is slightly imperfect (80% takes guaranteed mine) so it's fun & beatable!
        if (certainMines.isNotEmpty() && random.nextFloat() < 0.80f) {
            return certainMines.random(random)
        }

        // Otherwise pick a cell with high probability near numbers or an unrevealed cell
        val allHidden = buildList {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (!grid[r][c].isRevealed) add(r to c)
                }
            }
        }
        if (allHidden.isEmpty()) return null

        val nonSafeCandidates = allHidden.filterNot { it in certainSafe }
        return if (nonSafeCandidates.isNotEmpty()) {
            nonSafeCandidates.random(random)
        } else {
            allHidden.random(random)
        }
    }

    fun buildViewForSeat(viewerSeat: Int): DuelGameView {
        val foundMines = scores[0] + scores[1]
        val remainingMines = (boardSize.totalMines - foundMines).coerceAtLeast(0)

        val publicPlayers = seats.mapIndexed { idx, seat ->
            PublicDuelPlayer(
                seatIndex = idx,
                name = seat.name,
                score = scores[idx],
                isBot = seat.seatType == DuelSeatType.BOT,
                isCurrentTurn = winnerSeat == null && currentTurnSeat == idx
            )
        }

        val publicBoard = List(boardSize.rows) { r ->
            List(boardSize.cols) { c ->
                val cell = grid[r][c]
                if (!cell.isRevealed) {
                    PublicDuelCell(row = r, col = c, isRevealed = false)
                } else {
                    PublicDuelCell(
                        row = r,
                        col = c,
                        isRevealed = true,
                        adjacentMines = if (cell.isMine) 0 else cell.adjacentMines,
                        capturedBySeat = cell.capturedBySeat,
                        isUnclaimedEndMine = cell.isMine && cell.capturedBySeat == null
                    )
                }
            }
        }

        return DuelGameView(
            boardSize = boardSize,
            rows = boardSize.rows,
            cols = boardSize.cols,
            totalMines = boardSize.totalMines,
            targetScore = boardSize.targetMinesToWin,
            remainingUnfoundMines = remainingMines,
            mySeatIndex = viewerSeat,
            currentTurnSeat = currentTurnSeat,
            isPassAndPlay = isPassAndPlay,
            bonusTurnActive = bonusTurnActive,
            lastMoveRow = lastMoveRow,
            lastMoveCol = lastMoveCol,
            winnerSeat = winnerSeat,
            players = publicPlayers,
            board = publicBoard
        )
    }

    private fun placeMinesWithSafeOpening(safeRow: Int, safeCol: Int, random: Random) {
        val safeZone = buildSet {
            add(safeRow to safeCol)
            neighborsOf(safeRow, safeCol).forEach { add(it) }
        }

        val allCoords = buildList(boardSize.rows * boardSize.cols) {
            for (r in 0 until boardSize.rows) {
                for (c in 0 until boardSize.cols) {
                    add(r to c)
                }
            }
        }

        val outside = allCoords.filterNot { it in safeZone }
        val pool = if (outside.size >= boardSize.totalMines) {
            outside
        } else {
            allCoords.filterNot { it == (safeRow to safeCol) }
        }

        val chosenMines = pool.shuffled(random).take(boardSize.totalMines).toSet()
        for ((r, c) in chosenMines) {
            grid[r][c].isMine = true
        }

        for (r in 0 until boardSize.rows) {
            for (c in 0 until boardSize.cols) {
                if (!grid[r][c].isMine) {
                    grid[r][c].adjacentMines = neighborsOf(r, c).count { (nr, nc) -> grid[nr][nc].isMine }
                }
            }
        }
        minesPlaced = true
    }

    private fun floodRevealSafe(startR: Int, startC: Int) {
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(startR to startC)

        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            val cell = grid[r][c]
            if (cell.isRevealed || cell.isMine) continue

            cell.isRevealed = true
            if (cell.adjacentMines == 0) {
                for ((nr, nc) in neighborsOf(r, c)) {
                    val neighbor = grid[nr][nc]
                    if (!neighbor.isRevealed && !neighbor.isMine) {
                        queue.add(nr to nc)
                    }
                }
            }
        }
    }

    private fun revealRemainingUnclaimedMines() {
        for (r in 0 until boardSize.rows) {
            for (c in 0 until boardSize.cols) {
                val cell = grid[r][c]
                if (cell.isMine && !cell.isRevealed) {
                    cell.isRevealed = true
                }
            }
        }
    }

    private fun checkExhaustionWin() {
        val anyHidden = grid.any { row -> row.any { !it.isRevealed } }
        if (!anyHidden && winnerSeat == null) {
            winnerSeat = if (scores[0] >= scores[1]) 0 else 1
        }
    }

    private fun inBounds(r: Int, c: Int): Boolean =
        r in 0 until boardSize.rows && c in 0 until boardSize.cols

    private fun neighborsOf(r: Int, c: Int): List<Pair<Int, Int>> =
        neighborOffsets.mapNotNull { (dr, dc) ->
            val nr = r + dr
            val nc = c + dc
            if (inBounds(nr, nc)) nr to nc else null
        }
}

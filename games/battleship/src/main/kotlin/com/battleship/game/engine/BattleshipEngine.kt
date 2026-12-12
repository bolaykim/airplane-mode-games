package com.battleship.game.engine

import com.airplanemodegames.i18n.trText
import com.battleship.game.model.BattleshipGameView
import com.battleship.game.model.MatchPhase
import com.battleship.game.model.NavalGridPreset
import com.battleship.game.model.NavalLobbySeat
import com.battleship.game.model.NavalSeatType
import com.battleship.game.model.PlacedShip
import com.battleship.game.model.PublicCommanderInfo
import com.battleship.game.model.ShipHealthBadge
import com.battleship.game.model.ShotState
import com.battleship.game.model.defaultNavalBotName
import kotlin.random.Random

class BattleshipEngine {

    var preset: NavalGridPreset = NavalGridPreset.CLASSIC_10
        private set
    var seats: List<NavalLobbySeat> = emptyList()
        private set
    var isPassAndPlay: Boolean = false
        private set
    var phase: MatchPhase = MatchPhase.FLEET_SETUP
        private set

    private val fleets = arrayOf<List<PlacedShip>>(emptyList(), emptyList())
    private val fleetReady = BooleanArray(2)
    // shotsOnSeat[targetSeat][r][c] stores shots fired AT targetSeat's ocean
    private var shotsOnSeat: Array<Array<Array<ShotState>>> = emptyArray()

    var currentTurnSeat: Int = 0
        private set
    var bonusShotActive: Boolean = false
        private set
    var lastShotRow: Int? = null
        private set
    var lastShotCol: Int? = null
        private set
    var lastShotBanner: String? = null
        private set
    var winnerSeat: Int? = null
        private set

    fun startSetup(
        gridPreset: NavalGridPreset,
        matchSeats: List<NavalLobbySeat>,
        passAndPlay: Boolean,
        startingSeat: Int = 0,
        random: Random = Random.Default
    ) {
        preset = gridPreset
        seats = matchSeats
        isPassAndPlay = passAndPlay
        phase = MatchPhase.FLEET_SETUP
        currentTurnSeat = startingSeat.coerceIn(0, 1)
        bonusShotActive = false
        lastShotRow = null
        lastShotCol = null
        lastShotBanner = null
        winnerSeat = null

        val n = gridPreset.gridSize
        shotsOnSeat = Array(2) {
            Array(n) { Array(n) { ShotState.UNTARGETED } }
        }

        for (seatIdx in 0..1) {
            fleets[seatIdx] = FleetPlacementHelper.generateRandomFleet(gridPreset, random)
            fleetReady[seatIdx] = matchSeats.getOrNull(seatIdx)?.seatType == NavalSeatType.BOT
        }
    }

    fun replaceSeatWithBot(seatIndex: Int, botName: String = defaultNavalBotName()) {
        if (seatIndex !in seats.indices) return
        seats = seats.mapIndexed { idx, s ->
            if (idx == seatIndex) s.copy(name = botName, seatType = NavalSeatType.BOT) else s
        }
        if (phase == MatchPhase.FLEET_SETUP && !fleetReady[seatIndex]) {
            fleetReady[seatIndex] = true
            if (fleetReady[0] && fleetReady[1]) {
                phase = MatchPhase.BATTLE
            }
        }
    }

    fun submitFleet(seatIndex: Int, ships: List<PlacedShip>): Boolean {
        if (phase != MatchPhase.FLEET_SETUP) return false
        if (seatIndex !in 0..1) return false
        if (!FleetPlacementHelper.isValidFleet(preset, ships)) return false

        fleets[seatIndex] = ships
        fleetReady[seatIndex] = true

        if (fleetReady[0] && fleetReady[1]) {
            phase = MatchPhase.BATTLE
        }
        return true
    }

    /**
     * Fires a torpedo from [shooterSeat] at the opponent's ocean coordinate ([row], [col]).
     * Returns `true` if the shot was legal and executed.
     */
    fun fireTorpedo(shooterSeat: Int, row: Int, col: Int): Boolean {
        if (phase != MatchPhase.BATTLE || winnerSeat != null) return false
        if (shooterSeat != currentTurnSeat) return false
        val n = preset.gridSize
        if (row !in 0 until n || col !in 0 until n) return false

        val defenderSeat = 1 - shooterSeat
        val board = shotsOnSeat[defenderSeat]
        if (board[row][col] != ShotState.UNTARGETED) return false

        lastShotRow = row
        lastShotCol = col

        val hitShip = fleets[defenderSeat].find { ship ->
            ship.occupiedCells().any { (sr, sc) -> sr == row && sc == col }
        }

        if (hitShip != null) {
            board[row][col] = ShotState.HIT

            // Check if every segment of hitShip is now hit
            val allHit = hitShip.occupiedCells().all { (sr, sc) ->
                board[sr][sc] == ShotState.HIT || board[sr][sc] == ShotState.SUNK
            }
            if (allHit) {
                for ((sr, sc) in hitShip.occupiedCells()) {
                    board[sr][sc] = ShotState.SUNK
                }
            }

            // Check if all ships of defender are sunk
            val allFleetSunk = fleets[defenderSeat].all { ship ->
                isShipSunk(defenderSeat, ship)
            }

            val shipLabel = preset.localizedShipNameFor(hitShip.id, hitShip.name)
            if (allFleetSunk) {
                phase = MatchPhase.GAME_OVER
                winnerSeat = shooterSeat
                bonusShotActive = false
                lastShotBanner = trText(
                    "Sunk $shipLabel! Victory!",
                    "$shipLabel batırıldı! Zafer!",
                    "$shipLabel versenkt! Sieg!",
                    "$shipLabel coulé ! Victoire !",
                    "¡$shipLabel hundido! ¡Victoria!",
                    "击沉$shipLabel！胜利！"
                )
            } else {
                // Classic Amiral Battı rule: scoring a Hit or Sink grants a Bonus Shot!
                bonusShotActive = true
                lastShotBanner = if (allHit) {
                    trText(
                        "Sunk $shipLabel!",
                        "$shipLabel batırıldı!",
                        "$shipLabel versenkt!",
                        "$shipLabel coulé !",
                        "¡$shipLabel hundido!",
                        "击沉$shipLabel！"
                    )
                } else {
                    trText(
                        "Direct Hit!",
                        "Tam İsabet!",
                        "Volltreffer!",
                        "Touché !",
                        "¡Impacto directo!",
                        "直接命中！"
                    )
                }
            }
            return true
        } else {
            board[row][col] = ShotState.MISS
            bonusShotActive = false
            lastShotBanner = trText(
                "Splash • Miss",
                "Su Sıçradı • İska",
                "Platsch • Daneben",
                "Plouf • Manqué",
                "Agua • Fallo",
                "水花 • 未命中"
            )
            currentTurnSeat = defenderSeat
            return true
        }
    }

    /**
     * Fair Hunt-and-Target Naval AI: inspects ONLY public shot states on [defenderSeat]'s radar.
     */
    fun chooseSmartBotShot(
        shooterSeat: Int,
        random: Random = Random.Default
    ): Pair<Int, Int>? {
        if (phase != MatchPhase.BATTLE || winnerSeat != null) return null
        val defenderSeat = 1 - shooterSeat
        val radar = shotsOnSeat[defenderSeat]
        val n = preset.gridSize

        // 1. Target Mode: check for unsunk HIT cells
        val unsunkHits = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (radar[r][c] == ShotState.HIT) unsunkHits.add(r to c)
            }
        }

        if (unsunkHits.isNotEmpty()) {
            // Check if 2+ hits align horizontally or vertically to extend along that line!
            val lineTargets = mutableSetOf<Pair<Int, Int>>()
            for ((r, c) in unsunkHits) {
                val hasHorizBuddy = (c > 0 && radar[r][c - 1] == ShotState.HIT) ||
                    (c + 1 < n && radar[r][c + 1] == ShotState.HIT)
                val hasVertBuddy = (r > 0 && radar[r - 1][c] == ShotState.HIT) ||
                    (r + 1 < n && radar[r + 1][c] == ShotState.HIT)

                if (hasHorizBuddy) {
                    if (c > 0 && radar[r][c - 1] == ShotState.UNTARGETED) lineTargets.add(r to (c - 1))
                    if (c + 1 < n && radar[r][c + 1] == ShotState.UNTARGETED) lineTargets.add(r to (c + 1))
                }
                if (hasVertBuddy) {
                    if (r > 0 && radar[r - 1][c] == ShotState.UNTARGETED) lineTargets.add((r - 1) to c)
                    if (r + 1 < n && radar[r + 1][c] == ShotState.UNTARGETED) lineTargets.add((r + 1) to c)
                }
            }
            if (lineTargets.isNotEmpty()) {
                return lineTargets.random(random)
            }

            // Single hit(s): probe orthogonal neighbors
            val orthoTargets = mutableSetOf<Pair<Int, Int>>()
            val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
            for ((r, c) in unsunkHits) {
                for ((dr, dc) in dirs) {
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until n && nc in 0 until n && radar[nr][nc] == ShotState.UNTARGETED) {
                        orthoTargets.add(nr to nc)
                    }
                }
            }
            if (orthoTargets.isNotEmpty()) {
                return orthoTargets.random(random)
            }
        }

        // 2. Hunt Mode: checkerboard parity filtered by minimum surviving ship size
        val minSurvivingSize = fleets[defenderSeat]
            .filterNot { isShipSunk(defenderSeat, it) }
            .minOfOrNull { it.size } ?: 2

        val untargeted = mutableListOf<Pair<Int, Int>>()
        val parityCandidates = mutableListOf<Pair<Int, Int>>()

        for (r in 0 until n) {
            for (c in 0 until n) {
                if (radar[r][c] == ShotState.UNTARGETED) {
                    untargeted.add(r to c)
                    if ((r + c) % 2 == 0 && canCellFitShipLength(radar, n, r, c, minSurvivingSize)) {
                        parityCandidates.add(r to c)
                    }
                }
            }
        }

        return when {
            parityCandidates.isNotEmpty() -> parityCandidates.random(random)
            untargeted.isNotEmpty() -> untargeted.random(random)
            else -> null
        }
    }

    fun buildViewForSeat(viewerSeat: Int): BattleshipGameView {
        val opponentSeat = 1 - viewerSeat
        val commanders = seats.mapIndexed { idx, seat ->
            val shipsAlive = fleets[idx].count { !isShipSunk(idx, it) }
            PublicCommanderInfo(
                seatIndex = idx,
                name = seat.name,
                isBot = seat.seatType == NavalSeatType.BOT,
                fleetReady = fleetReady[idx],
                shipsRemaining = shipsAlive,
                totalShips = fleets[idx].size,
                isCurrentTurn = phase == MatchPhase.BATTLE && currentTurnSeat == idx
            )
        }

        val incoming = shotsOnSeat[viewerSeat].map { it.toList() }
        val radar = shotsOnSeat[opponentSeat].map { it.toList() }

        // Only reveal opponent ships that are completely SUNK (or when game is over!)
        val revealedEnemyShips = fleets[opponentSeat].filter { ship ->
            phase == MatchPhase.GAME_OVER || isShipSunk(opponentSeat, ship)
        }

        val enemyHealth = fleets[opponentSeat].map { ship ->
            ShipHealthBadge(
                id = ship.id,
                name = ship.name,
                size = ship.size,
                isSunk = isShipSunk(opponentSeat, ship)
            )
        }

        return BattleshipGameView(
            preset = preset,
            gridSize = preset.gridSize,
            phase = phase,
            mySeatIndex = viewerSeat,
            currentTurnSeat = currentTurnSeat,
            isPassAndPlay = isPassAndPlay,
            bonusShotActive = bonusShotActive,
            lastShotRow = lastShotRow,
            lastShotCol = lastShotCol,
            lastShotBanner = lastShotBanner,
            winnerSeat = winnerSeat,
            commanders = commanders,
            myShips = fleets[viewerSeat],
            incomingShotsOnMe = incoming,
            enemyRadar = radar,
            sunkEnemyShips = revealedEnemyShips,
            enemyFleetHealth = enemyHealth
        )
    }

    private fun isShipSunk(ownerSeat: Int, ship: PlacedShip): Boolean {
        val board = shotsOnSeat[ownerSeat]
        return ship.occupiedCells().all { (r, c) -> board[r][c] == ShotState.SUNK }
    }

    private fun canCellFitShipLength(
        radar: Array<Array<ShotState>>,
        n: Int,
        row: Int,
        col: Int,
        length: Int
    ): Boolean {
        var horizSpan = 1
        var cLeft = col - 1
        while (cLeft >= 0 && radar[row][cLeft] == ShotState.UNTARGETED) {
            horizSpan++
            cLeft--
        }
        var cRight = col + 1
        while (cRight < n && radar[row][cRight] == ShotState.UNTARGETED) {
            horizSpan++
            cRight++
        }
        if (horizSpan >= length) return true

        var vertSpan = 1
        var rUp = row - 1
        while (rUp >= 0 && radar[rUp][col] == ShotState.UNTARGETED) {
            vertSpan++
            rUp--
        }
        var rDown = row + 1
        while (rDown < n && radar[rDown][col] == ShotState.UNTARGETED) {
            vertSpan++
            rDown++
        }
        return vertSpan >= length
    }
}

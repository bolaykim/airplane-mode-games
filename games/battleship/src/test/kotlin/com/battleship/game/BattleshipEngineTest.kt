package com.battleship.game

import com.battleship.game.engine.BattleshipEngine
import com.battleship.game.engine.FleetPlacementHelper
import com.battleship.game.model.MatchPhase
import com.battleship.game.model.NavalGridPreset
import com.battleship.game.model.NavalLobbySeat
import com.battleship.game.model.NavalSeatType
import com.battleship.game.model.ShotState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BattleshipEngineTest {

    private val humanSeats = listOf(
        NavalLobbySeat(0, "Alpha", NavalSeatType.LOCAL_HUMAN),
        NavalLobbySeat(1, "Bravo", NavalSeatType.LOCAL_HUMAN)
    )

    @Test
    fun randomFleetGenerationMoveAndRotateAreValid() {
        for (preset in NavalGridPreset.entries) {
            val fleet = FleetPlacementHelper.generateRandomFleet(preset, Random(42))
            assertTrue(FleetPlacementHelper.isValidFleet(preset, fleet))
        }
    }

    @Test
    fun hitGrantsBonusTurnAndSinkUpgradesAllShipCells() {
        val engine = BattleshipEngine()
        engine.startSetup(NavalGridPreset.QUICK_8, humanSeats, passAndPlay = true, random = Random(7))

        val p0Fleet = engine.buildViewForSeat(0).myShips
        val p1Fleet = engine.buildViewForSeat(1).myShips
        assertTrue(engine.submitFleet(0, p0Fleet))
        assertEquals(MatchPhase.FLEET_SETUP, engine.phase)
        assertTrue(engine.submitFleet(1, p1Fleet))
        assertEquals(MatchPhase.BATTLE, engine.phase)

        // Unsunk enemy ships must remain hidden on Seat 0's radar!
        assertTrue(engine.buildViewForSeat(0).sunkEnemyShips.isEmpty())

        // Player 0 hits every segment of Player 1's smallest ship -> stays Player 0's turn throughout!
        val targetShip = p1Fleet.last()
        val cells = targetShip.occupiedCells()
        for ((idx, coord) in cells.withIndex()) {
            assertTrue(engine.fireTorpedo(0, coord.first, coord.second))
            assertEquals(0, engine.currentTurnSeat)
            assertTrue(engine.bonusShotActive)
            val radarCell = engine.buildViewForSeat(0).enemyRadar[coord.first][coord.second]
            if (idx < cells.lastIndex) {
                assertEquals(ShotState.HIT, radarCell)
            } else {
                assertEquals(ShotState.SUNK, radarCell)
            }
        }
        assertEquals(1, engine.buildViewForSeat(0).sunkEnemyShips.size)

        // Firing at an empty water cell misses and passes turn to Seat 1
        val occupiedSet = p1Fleet.flatMap { it.occupiedCells() }.toSet()
        val waterCell = (0 until 8).flatMap { r -> (0 until 8).map { c -> r to c } }
            .first { it !in occupiedSet }
        assertTrue(engine.fireTorpedo(0, waterCell.first, waterCell.second))
        assertFalse(engine.bonusShotActive)
        assertEquals(1, engine.currentTurnSeat)
    }

    @Test
    fun huntTargetNavalAiCompletesFullMatch() {
        val botSeats = listOf(
            NavalLobbySeat(0, "Bot 1", NavalSeatType.BOT),
            NavalLobbySeat(1, "Bot 2", NavalSeatType.BOT)
        )
        val engine = BattleshipEngine()
        engine.startSetup(NavalGridPreset.CLASSIC_10, botSeats, passAndPlay = false, random = Random(99))
        // Both bots auto-ready on startSetup -> submit one to trigger phase transition or check
        engine.submitFleet(0, engine.buildViewForSeat(0).myShips)
        assertEquals(MatchPhase.BATTLE, engine.phase)

        var safety = 0
        while (engine.phase != MatchPhase.GAME_OVER && safety < 250) {
            val shooter = engine.currentTurnSeat
            val shot = engine.chooseSmartBotShot(shooter, Random(safety)) ?: break
            assertTrue(engine.fireTorpedo(shooter, shot.first, shot.second))
            safety++
        }

        assertEquals(MatchPhase.GAME_OVER, engine.phase)
        assertNotNull(engine.winnerSeat)
    }
}

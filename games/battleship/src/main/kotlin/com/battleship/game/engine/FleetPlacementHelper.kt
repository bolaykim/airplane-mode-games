package com.battleship.game.engine

import com.battleship.game.model.NavalGridPreset
import com.battleship.game.model.PlacedShip
import kotlin.random.Random

object FleetPlacementHelper {

    fun generateRandomFleet(
        preset: NavalGridPreset,
        random: Random = Random.Default
    ): List<PlacedShip> {
        val n = preset.gridSize
        val placed = mutableListOf<PlacedShip>()
        val occupied = HashSet<Pair<Int, Int>>()

        for (spec in preset.fleet) {
            var success = false
            var attempts = 0
            while (!success && attempts < 400) {
                attempts++
                val horiz = random.nextBoolean()
                val maxR = if (horiz) n - 1 else n - spec.size
                val maxC = if (horiz) n - spec.size else n - 1
                val r = random.nextInt(0, maxR + 1)
                val c = random.nextInt(0, maxC + 1)
                val candidate = PlacedShip(
                    id = spec.id,
                    name = spec.name,
                    size = spec.size,
                    row = r,
                    col = c,
                    horizontal = horiz
                )
                val cells = candidate.occupiedCells()
                if (cells.none { it in occupied }) {
                    occupied.addAll(cells)
                    placed.add(candidate)
                    success = true
                }
            }
            if (!success) {
                // Deterministic row scan fallback
                outer@ for (r in 0 until n) {
                    for (c in 0..(n - spec.size)) {
                        val candidate = PlacedShip(spec.id, spec.name, spec.size, r, c, true)
                        val cells = candidate.occupiedCells()
                        if (cells.none { it in occupied }) {
                            occupied.addAll(cells)
                            placed.add(candidate)
                            break@outer
                        }
                    }
                }
            }
        }
        return placed
    }

    fun moveShip(
        fleet: List<PlacedShip>,
        gridSize: Int,
        shipId: Int,
        targetRow: Int,
        targetCol: Int
    ): List<PlacedShip>? {
        val current = fleet.find { it.id == shipId } ?: return null
        val clampedRow = if (current.horizontal) {
            targetRow.coerceIn(0, gridSize - 1)
        } else {
            targetRow.coerceIn(0, gridSize - current.size)
        }
        val clampedCol = if (current.horizontal) {
            targetCol.coerceIn(0, gridSize - current.size)
        } else {
            targetCol.coerceIn(0, gridSize - 1)
        }

        val moved = current.copy(row = clampedRow, col = clampedCol)
        val otherOccupied = fleet.filter { it.id != shipId }.flatMap { it.occupiedCells() }.toSet()
        if (moved.occupiedCells().any { it in otherOccupied }) return null

        return fleet.map { if (it.id == shipId) moved else it }
    }

    fun rotateShip(
        fleet: List<PlacedShip>,
        gridSize: Int,
        shipId: Int
    ): List<PlacedShip>? {
        val current = fleet.find { it.id == shipId } ?: return null
        val newHoriz = !current.horizontal
        val clampedRow = if (newHoriz) {
            current.row.coerceIn(0, gridSize - 1)
        } else {
            current.row.coerceIn(0, gridSize - current.size)
        }
        val clampedCol = if (newHoriz) {
            current.col.coerceIn(0, gridSize - current.size)
        } else {
            current.col.coerceIn(0, gridSize - 1)
        }

        val rotated = current.copy(row = clampedRow, col = clampedCol, horizontal = newHoriz)
        val otherOccupied = fleet.filter { it.id != shipId }.flatMap { it.occupiedCells() }.toSet()
        if (rotated.occupiedCells().any { it in otherOccupied }) return null

        return fleet.map { if (it.id == shipId) rotated else it }
    }

    fun isValidFleet(preset: NavalGridPreset, ships: List<PlacedShip>): Boolean {
        if (ships.size != preset.fleet.size) return false
        val expectedById = preset.fleet.associateBy { it.id }
        val seenIds = HashSet<Int>()
        val occupied = HashSet<Pair<Int, Int>>()

        for (ship in ships) {
            val spec = expectedById[ship.id] ?: return false
            if (!seenIds.add(ship.id)) return false
            if (ship.size != spec.size) return false

            for ((r, c) in ship.occupiedCells()) {
                if (r !in 0 until preset.gridSize || c !in 0 until preset.gridSize) return false
                if (!occupied.add(r to c)) return false
            }
        }
        return true
    }
}

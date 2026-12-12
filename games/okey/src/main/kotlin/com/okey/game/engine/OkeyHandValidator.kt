package com.okey.game.engine

import com.okey.game.model.OkeyTile
import com.okey.game.model.RACK_COLUMNS
import com.okey.game.model.RACK_SLOTS
import com.okey.game.model.TileColor
import com.okey.game.model.WinType

object OkeyHandValidator {

    /**
     * Checks whether a 14-tile hand is a valid winning Okey hand.
     * Returns [WinType.STANDARD], [WinType.SEVEN_PAIRS], or null if not winning.
     */
    fun validateWinningHand(
        tiles: List<OkeyTile>,
        okeyColor: TileColor,
        okeyNumber: Int
    ): WinType? {
        if (tiles.size != 14) return null

        val wildcards = tiles.count { it.isRealOkey(okeyColor, okeyNumber) }
        val normals = tiles.filter { !it.isRealOkey(okeyColor, okeyNumber) }

        if (isValidStandardMelds(normals, wildcards, okeyColor, okeyNumber)) {
            return WinType.STANDARD
        }
        if (isValidSevenPairs(normals, wildcards, okeyColor, okeyNumber)) {
            return WinType.SEVEN_PAIRS
        }
        return null
    }

    /**
     * Given a 15-tile hand, returns all tiles that can be discarded to immediately win,
     * paired with the resulting [WinType] (upgraded to [WinType.OKEY_DISCARD] if the discarded tile is a real Okey).
     */
    fun findWinningDiscards(
        hand15: List<OkeyTile>,
        okeyColor: TileColor,
        okeyNumber: Int
    ): List<Pair<OkeyTile, WinType>> {
        if (hand15.size != 15) return emptyList()
        val results = mutableListOf<Pair<OkeyTile, WinType>>()
        for (i in hand15.indices) {
            val candidateDiscard = hand15[i]
            val remaining14 = hand15.filterIndexed { idx, _ -> idx != i }
            val baseWin = validateWinningHand(remaining14, okeyColor, okeyNumber)
            if (baseWin != null) {
                val finalWin = if (candidateDiscard.isRealOkey(okeyColor, okeyNumber)) {
                    WinType.OKEY_DISCARD
                } else {
                    baseWin
                }
                results += candidateDiscard to finalWin
            }
        }
        return results
    }

    fun isValidSevenPairs(
        normals: List<OkeyTile>,
        wildcards: Int,
        okeyColor: TileColor,
        okeyNumber: Int
    ): Boolean {
        if (normals.size + wildcards != 14) return false
        val freq = mutableMapOf<Pair<TileColor, Int>, Int>()
        for (t in normals) {
            val c = t.effectiveColor(okeyColor) ?: return false
            val n = t.effectiveNumber(okeyNumber)
            val key = c to n
            freq[key] = (freq[key] ?: 0) + 1
        }
        val neededWildcards = freq.values.sumOf { it % 2 }
        return neededWildcards <= wildcards && (wildcards - neededWildcards) % 2 == 0
    }

    fun isValidStandardMelds(
        normals: List<OkeyTile>,
        wildcards: Int,
        okeyColor: TileColor,
        okeyNumber: Int
    ): Boolean {
        if (normals.size + wildcards != 14) return false
        val counts = IntArray(52)
        for (t in normals) {
            val c = t.effectiveColor(okeyColor) ?: return false
            val n = t.effectiveNumber(okeyNumber)
            if (n !in 1..13) return false
            counts[c.ordinal * 13 + (n - 1)]++
        }
        return canPartitionMelds(counts, wildcards)
    }

    private fun canPartitionMelds(counts: IntArray, wildcards: Int): Boolean {
        var firstIdx = -1
        for (i in counts.indices) {
            if (counts[i] > 0) {
                firstIdx = i
                break
            }
        }
        if (firstIdx == -1) {
            return wildcards == 0
        }

        val colorIdx = firstIdx / 13
        val num = (firstIdx % 13) + 1 // 1..13

        // 1. Try Sets (Per) of size 3 or 4 at number `num`
        val otherColors = (0..3).filter { it != colorIdx }
        for (i in otherColors.indices) {
            for (j in i + 1 until otherColors.size) {
                if (trySet(counts, wildcards, num, intArrayOf(colorIdx, otherColors[i], otherColors[j]))) {
                    return true
                }
            }
        }
        if (trySet(counts, wildcards, num, intArrayOf(0, 1, 2, 3))) return true

        // 2. Try standard Runs (Seri) 1..13 containing `num`
        for (start in 1..num) {
            val minEnd = maxOf(num, start + 2)
            for (end in minEnd..13) {
                val runNums = IntArray(end - start + 1) { start + it }
                if (tryRun(counts, wildcards, colorIdx, runNums)) return true
            }
        }

        // 3. Try Runs wrapping to 1 at the end (e.g., 12-13-1, 11-12-13-1, ..., 2-..-13-1)
        if (num == 1 || num >= 2) {
            val maxStart = if (num == 1) 12 else minOf(num, 12)
            for (start in 2..maxStart) {
                val len = (13 - start + 1) + 1 // start..13 plus 1
                if (len >= 3) {
                    val runNums = IntArray(len) { idx ->
                        if (idx == len - 1) 1 else start + idx
                    }
                    if (tryRun(counts, wildcards, colorIdx, runNums)) return true
                }
            }
        }

        return false
    }

    private fun trySet(counts: IntArray, wildcards: Int, num: Int, colors: IntArray): Boolean {
        var needed = 0
        val decremented = IntArray(4)
        var decCount = 0
        for (c in colors) {
            val idx = c * 13 + (num - 1)
            if (counts[idx] > 0) {
                counts[idx]--
                decremented[decCount++] = idx
            } else {
                needed++
            }
        }
        val ok = needed <= wildcards && canPartitionMelds(counts, wildcards - needed)
        for (k in 0 until decCount) {
            counts[decremented[k]]++
        }
        return ok
    }

    private fun tryRun(counts: IntArray, wildcards: Int, colorIdx: Int, runNums: IntArray): Boolean {
        var needed = 0
        val base = colorIdx * 13
        val decremented = IntArray(runNums.size)
        var decCount = 0
        for (n in runNums) {
            val idx = base + (n - 1)
            if (counts[idx] > 0) {
                counts[idx]--
                decremented[decCount++] = idx
            } else {
                needed++
            }
        }
        val ok = needed <= wildcards && canPartitionMelds(counts, wildcards - needed)
        for (k in 0 until decCount) {
            counts[decremented[k]]++
        }
        return ok
    }

    /**
     * Auto-arranges tiles on the 2x15 wooden rack into runs & sets first, then leftovers.
     */
    fun autoArrangeStandard(
        rack: List<OkeyTile?>,
        okeyColor: TileColor,
        okeyNumber: Int
    ): List<OkeyTile?> {
        val tiles = rack.filterNotNull().toMutableList()
        val realOkeys = tiles.filter { it.isRealOkey(okeyColor, okeyNumber) }.toMutableList()
        val remaining = tiles.filter { !it.isRealOkey(okeyColor, okeyNumber) }.toMutableList()

        val groups = mutableListOf<List<OkeyTile>>()

        // Greedy extraction of natural runs (length >= 3)
        for (color in TileColor.entries) {
            var changed = true
            while (changed) {
                changed = false
                val byNum = remaining
                    .filter { it.effectiveColor(okeyColor) == color }
                    .sortedBy { it.effectiveNumber(okeyNumber) }
                if (byNum.size >= 3) {
                    val distinctNums = byNum.distinctBy { it.effectiveNumber(okeyNumber) }
                    var bestRun = emptyList<OkeyTile>()
                    var current = mutableListOf<OkeyTile>()
                    for (t in distinctNums) {
                        val n = t.effectiveNumber(okeyNumber)
                        if (current.isEmpty() || n == current.last().effectiveNumber(okeyNumber) + 1) {
                            current.add(t)
                        } else {
                            if (current.size >= 3 && current.size > bestRun.size) bestRun = current.toList()
                            current = mutableListOf(t)
                        }
                    }
                    if (current.size >= 3 && current.size > bestRun.size) bestRun = current.toList()
                    if (bestRun.size >= 3) {
                        groups.add(bestRun)
                        bestRun.forEach { remaining.remove(it) }
                        changed = true
                    }
                }
            }
        }

        // Greedy extraction of natural sets (3 or 4 distinct colors, same number)
        for (num in 1..13) {
            var changed = true
            while (changed) {
                changed = false
                val candidates = remaining
                    .filter { it.effectiveNumber(okeyNumber) == num }
                    .distinctBy { it.effectiveColor(okeyColor) }
                if (candidates.size >= 3) {
                    groups.add(candidates)
                    candidates.forEach { remaining.remove(it) }
                    changed = true
                }
            }
        }

        // Sort remaining tiles by color then number, and put Real Okeys at the end
        val sortedRest = remaining.sortedWith(
            compareBy<OkeyTile> { it.effectiveColor(okeyColor)?.ordinal ?: 99 }
                .thenBy { it.effectiveNumber(okeyNumber) }
        )

        return packGroupsIntoRack(groups, sortedRest + realOkeys)
    }

    /**
     * Auto-arranges tiles on the 2x15 wooden rack by pairs (for Çifte Gitme).
     */
    fun autoArrangePairs(
        rack: List<OkeyTile?>,
        okeyColor: TileColor,
        okeyNumber: Int
    ): List<OkeyTile?> {
        val tiles = rack.filterNotNull()
        val realOkeys = tiles.filter { it.isRealOkey(okeyColor, okeyNumber) }
        val normals = tiles.filter { !it.isRealOkey(okeyColor, okeyNumber) }

        val grouped = normals.groupBy {
            (it.effectiveColor(okeyColor)?.ordinal ?: 0) to it.effectiveNumber(okeyNumber)
        }

        val pairs = mutableListOf<List<OkeyTile>>()
        val singles = mutableListOf<OkeyTile>()

        grouped.toSortedMap(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second }).forEach { (_, list) ->
            if (list.size >= 2) {
                pairs.add(list.take(2))
                if (list.size > 2) singles.addAll(list.drop(2))
            } else {
                singles.addAll(list)
            }
        }

        return packGroupsIntoRack(pairs, singles + realOkeys)
    }

    private fun packGroupsIntoRack(
        groups: List<List<OkeyTile>>,
        leftovers: List<OkeyTile>
    ): List<OkeyTile?> {
        val slots = MutableList<OkeyTile?>(RACK_SLOTS) { null }
        var cursor = 0

        for (group in groups) {
            // If group wouldn't fit on current row, jump to next row
            val row = cursor / RACK_COLUMNS
            val col = cursor % RACK_COLUMNS
            if (col + group.size > RACK_COLUMNS && row == 0) {
                cursor = RACK_COLUMNS
            }
            for (t in group) {
                if (cursor < RACK_SLOTS) {
                    slots[cursor++] = t
                }
            }
            // Leave a 1-slot visual gap if not at end of row
            if (cursor % RACK_COLUMNS != 0 && cursor < RACK_SLOTS) {
                cursor++
            }
        }

        // Put leftovers on row 2 if possible, else fill any empty slots
        var leftCursor = if (cursor <= RACK_COLUMNS) RACK_COLUMNS else cursor
        for (t in leftovers) {
            while (leftCursor < RACK_SLOTS && slots[leftCursor] != null) {
                leftCursor++
            }
            if (leftCursor < RACK_SLOTS) {
                slots[leftCursor++] = t
            } else {
                val firstEmpty = slots.indexOfFirst { it == null }
                if (firstEmpty >= 0) slots[firstEmpty] = t
            }
        }
        return slots
    }
}

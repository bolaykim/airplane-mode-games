package com.okey.game.bot

import com.okey.game.engine.OkeyHandValidator
import com.okey.game.model.OkeyTile
import com.okey.game.model.TileColor
import com.okey.game.model.WinType

data class BotDiscardDecision(
    val tile: OkeyTile,
    val shouldFinish: Boolean
)

class OkeyBot {

    fun shouldDrawFromLeftDiscard(
        hand14: List<OkeyTile>,
        leftDiscardTop: OkeyTile?,
        okeyColor: TileColor,
        okeyNumber: Int
    ): Boolean {
        if (leftDiscardTop == null) return false
        if (leftDiscardTop.isRealOkey(okeyColor, okeyNumber)) return true

        val hand15 = hand14 + leftDiscardTop
        if (OkeyHandValidator.findWinningDiscards(hand15, okeyColor, okeyNumber).isNotEmpty()) {
            return true
        }

        // Check if it completes or joins a strong meld (2+ supporting neighbors/set-mates)
        val support = tileSupportScore(leftDiscardTop, hand14, okeyColor, okeyNumber)
        return support >= 5
    }

    fun chooseDiscardOrFinish(
        hand15: List<OkeyTile>,
        okeyColor: TileColor,
        okeyNumber: Int
    ): BotDiscardDecision {
        val winning = OkeyHandValidator.findWinningDiscards(hand15, okeyColor, okeyNumber)
        if (winning.isNotEmpty()) {
            val best = winning.maxByOrNull { (_, winType) ->
                when (winType) {
                    WinType.OKEY_DISCARD -> 3
                    WinType.SEVEN_PAIRS -> 2
                    WinType.STANDARD -> 1
                }
            }!!
            return BotDiscardDecision(tile = best.first, shouldFinish = true)
        }

        val candidates = hand15.filter { !it.isRealOkey(okeyColor, okeyNumber) }
            .ifEmpty { hand15 }

        val worstTile = candidates.minByOrNull { tile ->
            val others = hand15.filter { it.id != tile.id }
            tileSupportScore(tile, others, okeyColor, okeyNumber)
        } ?: hand15.first()

        return BotDiscardDecision(tile = worstTile, shouldFinish = false)
    }

    private fun tileSupportScore(
        tile: OkeyTile,
        others: List<OkeyTile>,
        okeyColor: TileColor,
        okeyNumber: Int
    ): Int {
        if (tile.isRealOkey(okeyColor, okeyNumber)) return 100
        val c = tile.effectiveColor(okeyColor) ?: return 0
        val n = tile.effectiveNumber(okeyNumber)

        var score = 0
        var sameNumDiffColor = 0
        var hasMinus1 = false
        var hasPlus1 = false
        var hasMinus2 = false
        var hasPlus2 = false
        var duplicateCount = 0

        for (other in others) {
            if (other.isRealOkey(okeyColor, okeyNumber)) continue
            val oc = other.effectiveColor(okeyColor) ?: continue
            val on = other.effectiveNumber(okeyNumber)
            if (oc == c) {
                if (on == n) duplicateCount++
                if (on == n - 1 || (n == 1 && on == 13)) hasMinus1 = true
                if (on == n + 1 || (n == 13 && on == 1)) hasPlus1 = true
                if (on == n - 2) hasMinus2 = true
                if (on == n + 2) hasPlus2 = true
            } else if (on == n) {
                sameNumDiffColor++
            }
        }

        if (hasMinus1 && hasPlus1) score += 8
        else if (hasMinus1 || hasPlus1) score += 4
        if (hasMinus2 && hasMinus1) score += 3
        if (hasPlus2 && hasPlus1) score += 3
        if (hasMinus2 || hasPlus2) score += 1

        if (sameNumDiffColor >= 2) score += 7
        else if (sameNumDiffColor == 1) score += 3

        // Slight penalty for duplicates in standard mode unless pairs are building up
        if (duplicateCount > 0) score += 1

        return score
    }
}

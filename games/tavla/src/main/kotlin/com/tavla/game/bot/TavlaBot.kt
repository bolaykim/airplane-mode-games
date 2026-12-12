package com.tavla.game.bot

import com.airplanemodegames.i18n.trText
import com.tavla.game.engine.BoardSnapshot
import com.tavla.game.engine.TavlaEngine
import com.tavla.game.engine.TavlaMoveGenerator
import com.tavla.game.model.CHECKERS_PER_PLAYER
import com.tavla.game.model.CheckerColor
import com.tavla.game.model.CheckerStep
import com.tavla.game.model.TurnPhase
import kotlin.random.Random

/**
 * Tactical Turkish Tavla AI Bot.
 *
 * Evaluates full legal multi-die turn outcomes considering:
 * - Bearing off & winning immediately
 * - Hitting opponent blots (sending opponent to the Bar = huge tempo swing)
 * - Building Kapı (made points of 2+ checkers), especially Golden Points (5, 4, 7, 20) & Primes
 * - Avoiding leaving exposed single blots (Açık), weighted heavier in dangerous home/inner zones
 * - Escaping back checkers & advancing pip race cleanly
 */
class TavlaBot(
    private val random: Random = Random.Default
) {
    sealed interface BotDecision {
        data object RollDice : BotDecision
        data class PlayStep(val step: CheckerStep) : BotDecision
        data object PassBlocked : BotDecision
    }

    fun chooseNextAction(engine: TavlaEngine, seatIndex: Int): BotDecision? {
        if (engine.currentTurnSeat != seatIndex || engine.isRoundOrMatchOver) return null

        return when (engine.phase) {
            TurnPhase.WAITING_FOR_ROLL -> BotDecision.RollDice
            TurnPhase.BLOCKED_NO_MOVES -> BotDecision.PassBlocked
            TurnPhase.MOVING -> {
                val color = CheckerColor.forSeat(seatIndex)
                val remaining = engine.currentDice?.remainingDice ?: return null
                val fullTurns = TavlaMoveGenerator.generateLegalFullTurns(
                    startBoard = engine.board,
                    color = color,
                    remainingDice = remaining
                )
                if (fullTurns.isEmpty()) {
                    val fallback = engine.getLegalSteps().firstOrNull() ?: return BotDecision.PassBlocked
                    BotDecision.PlayStep(fallback)
                } else {
                    val bestTurn = fullTurns.maxBy { (_, resultingBoard) ->
                        evaluateBoard(resultingBoard, color) + random.nextDouble(0.0, 0.35)
                    }
                    BotDecision.PlayStep(bestTurn.first.first())
                }
            }

            TurnPhase.ROUND_OVER, TurnPhase.MATCH_OVER -> null
        }
    }

    private fun evaluateBoard(board: BoardSnapshot, me: CheckerColor): Double {
        val opp = me.opponent()

        // 1. Immediate victory check
        if (board.borneOffCount(me) >= CHECKERS_PER_PLAYER) {
            return 100_000.0
        }

        var score = 0.0

        // 2. Borne-off checkers & Opponent on Bar (huge value in Tavla!)
        score += board.borneOffCount(me) * 42.0
        score -= board.borneOffCount(opp) * 40.0
        score += board.barCount(opp) * 55.0
        score -= board.barCount(me) * 60.0

        // 3. Pip race advantage
        val myPips = board.pipCount(me)
        val oppPips = board.pipCount(opp)
        score += (oppPips - myPips) * 0.85

        // Determine if players are in pure non-contact race (past each other)
        val isPureRace = isNonContactRace(board)

        // 4. Structural evaluation: Kapı (made points), Primes (consecutive walls), Blots (exposed singles)
        var consecutiveKapi = 0
        val pointOrder = if (me == CheckerColor.WHITE) (24 downTo 1) else (1..24)

        for (p in pointOrder) {
            val myCount = board.friendlyCount(me, p)
            val dist = if (me == CheckerColor.WHITE) p else 25 - p // 24 = deepest back, 1 = 1-point in home

            if (myCount >= 2) {
                consecutiveKapi++
                // Value made points (Kapı), especially home board (dist 1..6) and bar point (dist 7)
                val pointWeight = when (dist) {
                    5 -> 18.0 // Golden 5-point!
                    4 -> 16.0
                    7 -> 15.0 // Bar point
                    6 -> 14.5
                    3 -> 12.5
                    2 -> 9.5
                    1 -> 6.5
                    in 8..11 -> 9.0
                    in 18..21 -> 11.0 // Defensive anchor in opponent's home!
                    else -> 6.0
                }
                score += if (isPureRace) pointWeight * 0.35 else pointWeight

                // Bonus for prime walls (consecutive blocked points!)
                if (!isPureRace && consecutiveKapi >= 2) {
                    score += consecutiveKapi * 6.5
                }

                // Slight penalty for tall candlestick stacks (> 5 checkers piled on one point)
                if (myCount > 5) {
                    score -= (myCount - 5) * 4.5
                }
            } else {
                consecutiveKapi = 0
                if (myCount == 1 && !isPureRace) {
                    // Blot penalty: much riskier when opponent can directly hit it or when near our home board!
                    val canBeHit = canOpponentReachPoint(board, opp, p)
                    val baseBlotRisk = if (dist <= 8) 26.0 else if (dist <= 16) 19.0 else 12.0
                    score -= if (canBeHit) baseBlotRisk else (baseBlotRisk * 0.35)
                }
            }

            // Straggler penalty: encourage escaping lone back checkers from dist 23..24 when safe
            if (dist >= 22 && myCount > 0) {
                score -= myCount * 3.5
            }
        }

        return score
    }

    private fun isNonContactRace(board: BoardSnapshot): Boolean {
        if (board.whiteBar > 0 || board.blackBar > 0) return false
        var highestWhite = 0
        var lowestBlack = 25
        for (p in 1..24) {
            if (board.friendlyCount(CheckerColor.WHITE, p) > 0 && p > highestWhite) {
                highestWhite = p
            }
            if (board.friendlyCount(CheckerColor.BLACK, p) > 0 && p < lowestBlack) {
                lowestBlack = p
            }
        }
        // White moves down to 1, Black moves up to 24 -> non-contact when highestWhite < lowestBlack
        return highestWhite < lowestBlack
    }

    private fun canOpponentReachPoint(board: BoardSnapshot, opp: CheckerColor, targetPoint: Int): Boolean {
        if (board.barCount(opp) > 0) {
            // Opponent enters at 25-d (White) or d (Black)
            val neededDie = if (opp == CheckerColor.WHITE) 25 - targetPoint else targetPoint
            if (neededDie in 1..6) return true
            if (board.barCount(opp) >= 2) return false
        }
        // Direct single-die shot (distance 1..6)
        for (d in 1..6) {
            val oppSource = if (opp == CheckerColor.WHITE) targetPoint + d else targetPoint - d
            if (oppSource in 1..24 && board.friendlyCount(opp, oppSource) > 0) {
                return true
            }
        }
        return false
    }

    companion object {
        val TAVLA_BOT_NAMES = listOf(
            "Usta Kemal (Bot)",
            "Kaptan Selin (Bot)",
            "Pilot Bora (Bot)",
            "Düşeş Deniz (Bot)"
        )

        fun localizedBotName(index: Int = 0): String = when (index.mod(4)) {
            0 -> trText(
                "Master Kemal (Bot)",
                "Usta Kemal (Bot)",
                "Meister Kemal (Bot)",
                "Maître Kemal (Bot)",
                "Maestro Kemal (Bot)",
                "凯末尔大师 (AI)"
            )
            1 -> trText(
                "Capt. Selin (Bot)",
                "Kaptan Selin (Bot)",
                "Kpt. Selin (Bot)",
                "Cap. Selin (Bot)",
                "Cap. Selin (Bot)",
                "瑟琳机长 (AI)"
            )
            2 -> trText(
                "Pilot Bora (Bot)",
                "Pilot Bora (Bot)",
                "Pilot Bora (Bot)",
                "Pilote Bora (Bot)",
                "Piloto Bora (Bot)",
                "博拉飞行员 (AI)"
            )
            else -> trText(
                "Lucky Deniz (Bot)",
                "Düşeş Deniz (Bot)",
                "Glücks-Deniz (Bot)",
                "Deniz Chance (Bot)",
                "Deniz Suerte (Bot)",
                "幸运德尼兹 (AI)"
            )
        }
    }
}

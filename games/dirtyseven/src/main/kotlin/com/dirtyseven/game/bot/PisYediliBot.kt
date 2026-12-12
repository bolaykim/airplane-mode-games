package com.dirtyseven.game.bot

import com.airplanemodegames.i18n.trText
import com.dirtyseven.game.engine.PisYediliEngine
import com.dirtyseven.game.model.Card
import com.dirtyseven.game.model.Rank
import com.dirtyseven.game.model.Suit
import kotlin.random.Random

/**
 * Tactical Pis Yedili AI Bot designed to fill remaining seats up to 4 players.
 *
 * Strategy highlights:
 * 1. Under Dirty-7 stack (+3/+6/+9): plays a 7 whose suit aligns best with remaining hand.
 * 2. Threat response: if the next player in turn order has <= 2 cards, prioritizes 7 (+3),
 *    A (Skip), 10 (Reverse away), or J (switch suit away from activeSuit).
 * 3. Resource conservation: saves Wild Jacks (J) and Dirty Sevens (7) when normal cards
 *    can be played comfortably, unless down to <= 2 cards.
 * 4. Suit optimization: uses rank-matches to pivot onto its strongest suit, and picks its
 *    longest non-Jack suit when playing a Jack.
 * 5. Calls "TEK!" reliably (~92% of the time, with a small human-like chance to forget!).
 */
class PisYediliBot(
    private val random: Random = Random.Default,
    private val tekReliability: Double = 0.92
) {
    sealed interface BotDecision {
        data class Play(
            val card: Card,
            val chosenSuit: Suit?,
            val callTek: Boolean
        ) : BotDecision

        data object DrawOrTakePenalty : BotDecision
        data object PassAfterDraw : BotDecision
    }

    fun chooseMove(engine: PisYediliEngine, botSeat: Int): BotDecision {
        val seatState = engine.getSeats()[botSeat]
        val hand = seatState.hand
        val playable = engine.getPlayableCards(botSeat)

        if (playable.isEmpty()) {
            return if (engine.hasDrawnThisTurn) {
                BotDecision.PassAfterDraw
            } else {
                BotDecision.DrawOrTakePenalty
            }
        }

        val nextSeat = engine.nextSeatIndex(steps = 1)
        val prevSeat = engine.nextSeatIndex(steps = -1)
        val nextPlayerCount = engine.getSeats()[nextSeat].hand.size
        val prevPlayerCount = engine.getSeats()[prevSeat].hand.size
        val nextIsDangerous = nextPlayerCount <= 2

        val chosenCard = selectBestCard(
            hand = hand,
            playable = playable,
            activeSuit = engine.activeSuit,
            pendingDrawCount = engine.pendingDrawCount,
            nextIsDangerous = nextIsDangerous,
            nextPlayerCount = nextPlayerCount,
            prevPlayerCount = prevPlayerCount
        )

        val remainingAfterPlay = hand.filter { it.id != chosenCard.id }
        val chosenSuit = if (chosenCard.rank == Rank.JACK) {
            chooseBestSuit(remainingAfterPlay, avoidSuit = if (nextIsDangerous) engine.activeSuit else null)
        } else {
            null
        }

        val willHaveOneCard = hand.size == 2
        val callTek = willHaveOneCard && (random.nextDouble() < tekReliability)

        return BotDecision.Play(
            card = chosenCard,
            chosenSuit = chosenSuit,
            callTek = callTek
        )
    }

    private fun selectBestCard(
        hand: List<Card>,
        playable: List<Card>,
        activeSuit: Suit,
        pendingDrawCount: Int,
        nextIsDangerous: Boolean,
        nextPlayerCount: Int,
        prevPlayerCount: Int
    ): Card {
        // Only 1 choice? Instant pick
        if (playable.size == 1) return playable.first()

        // Suit counts among non-Jack cards in hand
        val suitCounts = Suit.entries.associateWith { suit ->
            hand.count { it.suit == suit && it.rank != Rank.JACK }
        }

        // Case 1: Stacking a 7 on an active +3/+6/+9 penalty
        if (pendingDrawCount > 0) {
            return playable.maxBy { card -> suitCounts[card.suit] ?: 0 }
        }

        // Case 2: Down to 2 cards — if holding a Jack + 1 normal card, play the normal card first
        // so the Wild Jack guarantees victory on the next turn!
        if (hand.size == 2) {
            val nonJacks = playable.filter { it.rank != Rank.JACK }
            if (nonJacks.isNotEmpty()) {
                return nonJacks.maxBy { scoreTacticalCard(it, suitCounts, activeSuit, nextIsDangerous, nextPlayerCount, prevPlayerCount) }
            }
        }

        // Case 3: Next player is about to win (<= 2 cards) — unleash disruption!
        if (nextIsDangerous) {
            playable.filter { it.rank == Rank.SEVEN }
                .maxByOrNull { suitCounts[it.suit] ?: 0 }
                ?.let { return it }

            playable.filter { it.rank == Rank.ACE }
                .maxByOrNull { suitCounts[it.suit] ?: 0 }
                ?.let { return it }

            if (prevPlayerCount > nextPlayerCount) {
                playable.filter { it.rank == Rank.TEN }
                    .maxByOrNull { suitCounts[it.suit] ?: 0 }
                    ?.let { return it }
            }
        }

        // Case 4: Standard play — conserve Jacks (and usually 7s) if good normal plays exist
        val regularPlayable = playable.filter { it.rank != Rank.JACK && it.rank != Rank.SEVEN }
        if (regularPlayable.isNotEmpty()) {
            return regularPlayable.maxBy {
                scoreTacticalCard(it, suitCounts, activeSuit, nextIsDangerous, nextPlayerCount, prevPlayerCount)
            }
        }

        // Otherwise play a 7 before spending a Wild Jack
        val sevens = playable.filter { it.rank == Rank.SEVEN }
        if (sevens.isNotEmpty()) {
            return sevens.maxBy { suitCounts[it.suit] ?: 0 }
        }

        return playable.first()
    }

    private fun scoreTacticalCard(
        card: Card,
        suitCounts: Map<Suit, Int>,
        activeSuit: Suit,
        nextIsDangerous: Boolean,
        nextPlayerCount: Int,
        prevPlayerCount: Int
    ): Int {
        var score = 0
        // Prefer ending on a suit where we hold more follow-up cards
        score += (suitCounts[card.suit] ?: 0) * 12

        // Slight bonus for shedding higher point cards first
        score += card.rank.pointValue

        // Bonus for pivoting from a weak suit onto a strong suit via rank match
        if (card.suit != activeSuit && (suitCounts[card.suit] ?: 0) > (suitCounts[activeSuit] ?: 0)) {
            score += 15
        }

        // Tactical value of Ace / 10
        if (card.rank == Rank.ACE && nextIsDangerous) score += 40
        if (card.rank == Rank.TEN && prevPlayerCount > nextPlayerCount + 1) score += 20

        return score
    }

    fun chooseBestSuit(remainingHand: List<Card>, avoidSuit: Suit? = null): Suit {
        val nonJacks = remainingHand.filter { it.rank != Rank.JACK }
        val pool = nonJacks.ifEmpty { remainingHand }
        if (pool.isEmpty()) {
            return Suit.entries.firstOrNull { it != avoidSuit } ?: Suit.SPADES
        }
        return Suit.entries.maxWithOrNull(
            compareBy<Suit> { suit -> pool.count { it.suit == suit } }
                .thenBy { suit -> if (suit == avoidSuit) 0 else 1 }
                .thenBy { suit -> pool.filter { it.suit == suit }.sumOf { it.rank.pointValue } }
        ) ?: Suit.SPADES
    }

    companion object {
        val AVIATION_BOT_NAMES = listOf(
            "Capt. Selin (Bot)",
            "Pilot Bora (Bot)",
            "Crew Deniz (Bot)",
            "Co-Pilot Arda (Bot)"
        )

        fun localizedBotNames(): List<String> = listOf(
            trText("Capt. Selin (Bot)", "Kpt. Selin (Bot)", "Kapt. Selin (Bot)", "Cmdt. Selin (Bot)", "Cap. Selin (Bot)", "机长 Selin (AI)"),
            trText("Pilot Bora (Bot)", "Pilot Bora (Bot)", "Pilot Bora (Bot)", "Pilote Bora (Bot)", "Piloto Bora (Bot)", "飞行员 Bora (AI)"),
            trText("Crew Deniz (Bot)", "Kabin Deniz (Bot)", "Crew Deniz (Bot)", "Équipage Deniz (Bot)", "Tripulante Deniz (Bot)", "乘务员 Deniz (AI)"),
            trText("Co-Pilot Arda (Bot)", "Yard. Pilot Arda (Bot)", "Co-Pilot Arda (Bot)", "Copilote Arda (Bot)", "Copiloto Arda (Bot)", "副机长 Arda (AI)")
        )
    }
}

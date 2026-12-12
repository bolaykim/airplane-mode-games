package com.dirtyseven.game

import com.dirtyseven.game.bluetooth.ClientActionDto
import com.dirtyseven.game.bluetooth.WireJson
import com.dirtyseven.game.bluetooth.WirePacket
import com.dirtyseven.game.bot.PisYediliBot
import com.dirtyseven.game.engine.PisYediliEngine
import com.dirtyseven.game.model.Card
import com.dirtyseven.game.model.LobbySeat
import com.dirtyseven.game.model.PlayDirection
import com.dirtyseven.game.model.Rank
import com.dirtyseven.game.model.SeatType
import com.dirtyseven.game.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PisYediliEngineAndBotTest {

    private fun sampleSeats(): List<LobbySeat> = listOf(
        LobbySeat(0, "Eren", SeatType.HOST_HUMAN),
        LobbySeat(1, "Friend", SeatType.BLUETOOTH_HUMAN, clientAddress = "AA:BB:CC:DD:EE:01"),
        LobbySeat(2, "Capt. Selin (Bot)", SeatType.BOT),
        LobbySeat(3, "Pilot Bora (Bot)", SeatType.BOT)
    )

    @Test
    fun dealsSevenCardsEachAndNonSpecialStarter() {
        val engine = PisYediliEngine(Random(42))
        engine.startNewMatch(sampleSeats())

        assertEquals(4, engine.getSeats().size)
        engine.getSeats().forEach { seat ->
            assertEquals(7, seat.hand.size)
        }
        assertFalse(engine.topDiscard.rank.isSpecial)
        assertEquals(23, engine.drawPileCount) // 52 - 28 - 1 = 23
    }

    @Test
    fun dirtySevenStacksPlusThreeAndBlocksJack() {
        val engine = PisYediliEngine(Random(7))
        engine.startNewMatch(sampleSeats(), startingSeat = 0)

        // Force Seat 0 and Seat 1 hands for deterministic 7 stacking test
        val s0 = engine.getSeats()[0]
        val s1 = engine.getSeats()[1]
        val s2 = engine.getSeats()[2]
        val starterSuit = engine.activeSuit

        val sevenMatchingSuit = Card(starterSuit, Rank.SEVEN)
        val anotherSeven = Card(Suit.entries.first { it != starterSuit }, Rank.SEVEN)
        val wildJack = Card(Suit.SPADES, Rank.JACK)

        s0.hand.clear()
        s0.hand.addAll(listOf(sevenMatchingSuit, Card(Suit.CLUBS, Rank.TWO), Card(Suit.HEARTS, Rank.THREE)))

        s1.hand.clear()
        s1.hand.addAll(listOf(anotherSeven, wildJack, Card(Suit.DIAMONDS, Rank.FOUR)))

        s2.hand.clear()
        s2.hand.addAll(listOf(wildJack, Card(Suit.CLUBS, Rank.FIVE), Card(Suit.HEARTS, Rank.SIX)))

        // Seat 0 plays 7 -> +3 pending on Seat 1
        val r1 = engine.playCard(0, sevenMatchingSuit.id)
        assertTrue(r1 is PisYediliEngine.MoveResult.Success)
        assertEquals(3, engine.pendingDrawCount)
        assertEquals(1, engine.currentTurnSeat)

        // Seat 1 CANNOT play Wild Jack on an active +3 stack, CAN stack another 7!
        assertFalse(engine.canPlayCard(1, wildJack))
        assertTrue(engine.canPlayCard(1, anotherSeven))

        val r2 = engine.playCard(1, anotherSeven.id)
        assertTrue(r2 is PisYediliEngine.MoveResult.Success)
        assertEquals(6, engine.pendingDrawCount)
        assertEquals(2, engine.currentTurnSeat)

        // Seat 2 has no 7 -> must take +6 penalty cards!
        val beforeCount = s2.hand.size
        val r3 = engine.drawOrTakePenalty(2)
        assertTrue(r3 is PisYediliEngine.MoveResult.Success)
        assertEquals(0, engine.pendingDrawCount)
        assertEquals(beforeCount + 6, s2.hand.size)
        assertEquals(3, engine.currentTurnSeat)
    }

    @Test
    fun tenReversesAndAceSkipsAndJackSwitchesSuit() {
        val engine = PisYediliEngine(Random(11))
        engine.startNewMatch(sampleSeats(), startingSeat = 0)
        val starterSuit = engine.activeSuit

        val tenCard = Card(starterSuit, Rank.TEN)
        val aceCard = Card(starterSuit, Rank.ACE)
        val jackCard = Card(Suit.CLUBS, Rank.JACK)

        engine.getSeats()[0].hand.apply {
            clear()
            addAll(listOf(tenCard, Card(Suit.HEARTS, Rank.TWO), Card(Suit.SPADES, Rank.THREE)))
        }
        engine.getSeats()[3].hand.apply {
            clear()
            addAll(listOf(aceCard, Card(Suit.HEARTS, Rank.FOUR), Card(Suit.SPADES, Rank.FIVE)))
        }
        engine.getSeats()[1].hand.apply {
            clear()
            addAll(listOf(jackCard, Card(Suit.DIAMONDS, Rank.EIGHT), Card(Suit.DIAMONDS, Rank.NINE)))
        }

        // Seat 0 plays 10 -> reverses to COUNTER_CLOCKWISE, next seat is 3!
        engine.playCard(0, tenCard.id)
        assertEquals(PlayDirection.COUNTER_CLOCKWISE, engine.direction)
        assertEquals(3, engine.currentTurnSeat)

        // Seat 3 plays Ace -> skips Seat 2 in counter-clockwise order, landing on Seat 1!
        engine.playCard(3, aceCard.id)
        assertEquals(1, engine.currentTurnSeat)

        // Seat 1 plays Jack and picks DIAMONDS!
        engine.playCard(1, jackCard.id, chosenSuit = Suit.DIAMONDS)
        assertEquals(Suit.DIAMONDS, engine.activeSuit)
        assertEquals(0, engine.currentTurnSeat)
    }

    @Test
    fun tekRuleRewardsDeclarationAndPenalizesForgetting() {
        val engine = PisYediliEngine(Random(99))
        engine.startNewMatch(sampleSeats(), startingSeat = 0)
        val suit = engine.activeSuit

        // Seat 0 forgets TEK! when going from 2 -> 1 card => gets +2 penalty cards (ends with 3 cards)
        val s0 = engine.getSeats()[0]
        val play0 = Card(suit, Rank.FOUR)
        s0.hand.clear()
        s0.hand.addAll(listOf(play0, Card(suit, Rank.FIVE)))
        engine.playCard(0, play0.id, callTekInline = false)
        assertEquals(3, s0.hand.size)

        // Seat 1 arms TEK! before going from 2 -> 1 card => stays at 1 card with declaredTek = true
        val s1 = engine.getSeats()[1]
        val play1 = Card(suit, Rank.SIX)
        s1.hand.clear()
        s1.hand.addAll(listOf(play1, Card(suit, Rank.EIGHT)))
        engine.setTekArmed(1, true)
        engine.playCard(1, play1.id)
        assertEquals(1, s1.hand.size)
        assertTrue(s1.declaredTek)
    }

    @Test
    fun fourBotsFinishFullQuickMatchCleanly() {
        val botSeats = (0..3).map { LobbySeat(it, "Bot $it", SeatType.BOT) }
        val engine = PisYediliEngine(Random(2026))
        val bot = PisYediliBot(Random(2026))
        engine.startNewMatch(botSeats, startingSeat = 0)

        var safetySteps = 0
        while (!engine.isGameOver && safetySteps < 500) {
            val turn = engine.currentTurnSeat
            when (val move = bot.chooseMove(engine, turn)) {
                is PisYediliBot.BotDecision.Play ->
                    engine.playCard(turn, move.card.id, move.chosenSuit, move.callTek)
                PisYediliBot.BotDecision.DrawOrTakePenalty ->
                    engine.drawOrTakePenalty(turn)
                PisYediliBot.BotDecision.PassAfterDraw ->
                    engine.passTurnAfterDraw(turn)
            }
            safetySteps++
        }

        assertTrue("Match should conclude well within 500 steps", engine.isGameOver)
        assertNotNull(engine.winnerSeatIndex)
        val view = engine.buildViewForSeat(0)
        assertEquals(4, view.standings.size)
        assertEquals(0, view.standings.first().remainingCards)
    }

    @Test
    fun bluetoothWireProtocolSerializesSanitizedStateAndActions() {
        val engine = PisYediliEngine(Random(123))
        engine.startNewMatch(sampleSeats(), startingSeat = 0)

        val seat1View = engine.buildViewForSeat(1)
        val encodedState = WireJson.encode(WirePacket.GameStateUpdate(seat1View))
        val decodedState = WireJson.decode(encodedState) as WirePacket.GameStateUpdate
        assertEquals(1, decodedState.view.mySeatIndex)
        assertEquals(7, decodedState.view.myHand.size)
        assertEquals(4, decodedState.view.players.size)

        val encodedAction = WireJson.encode(
            WirePacket.ActionRequest(ClientActionDto.PlayCard(cardId = 12, chosenSuit = Suit.HEARTS, callTekInline = true))
        )
        val decodedAction = WireJson.decode(encodedAction) as WirePacket.ActionRequest
        val play = decodedAction.action as ClientActionDto.PlayCard
        assertEquals(12, play.cardId)
        assertEquals(Suit.HEARTS, play.chosenSuit)
        assertTrue(play.callTekInline)
    }
}

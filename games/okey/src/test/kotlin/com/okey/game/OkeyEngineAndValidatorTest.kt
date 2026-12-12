package com.okey.game

import com.okey.game.bot.OkeyBot
import com.okey.game.engine.OkeyEngine
import com.okey.game.engine.OkeyHandValidator
import com.okey.game.model.LobbySeat
import com.okey.game.model.OkeyTile
import com.okey.game.model.SeatType
import com.okey.game.model.TileColor
import com.okey.game.model.TurnPhase
import com.okey.game.model.WinType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OkeyEngineAndValidatorTest {

    private fun t(id: Int, color: TileColor, num: Int) = OkeyTile(id, color, num, isFakeJoker = false)
    private fun fake(id: Int) = OkeyTile(id, null, 0, isFakeJoker = true)

    @Test
    fun deckHas106Tiles() {
        val deck = OkeyEngine.createDeck106()
        assertEquals(106, deck.size)
        assertEquals(2, deck.count { it.isFakeJoker })
        assertEquals(104, deck.count { !it.isFakeJoker })
        assertEquals(106, deck.map { it.id }.toSet().size)
    }

    @Test
    fun validStandardHandWithWrap12_13_1() {
        // Okey is Yellow 9
        val hand = listOf(
            t(1, TileColor.RED, 1), t(2, TileColor.RED, 2), t(3, TileColor.RED, 3),
            t(4, TileColor.BLUE, 12), t(5, TileColor.BLUE, 13), t(6, TileColor.BLUE, 1),
            t(7, TileColor.RED, 7), t(8, TileColor.BLACK, 7), t(9, TileColor.BLUE, 7), t(10, TileColor.YELLOW, 7),
            t(11, TileColor.BLACK, 4), t(12, TileColor.BLACK, 5), t(13, TileColor.BLACK, 6), t(14, TileColor.BLACK, 7)
        )
        assertEquals(WinType.STANDARD, OkeyHandValidator.validateWinningHand(hand, TileColor.YELLOW, 9))
    }

    @Test
    fun invalidWrap13_1_2Rejected() {
        val hand = listOf(
            t(1, TileColor.RED, 13), t(2, TileColor.RED, 1), t(3, TileColor.RED, 2),
            t(4, TileColor.BLUE, 4), t(5, TileColor.BLUE, 5), t(6, TileColor.BLUE, 6),
            t(7, TileColor.RED, 7), t(8, TileColor.BLACK, 7), t(9, TileColor.BLUE, 7), t(10, TileColor.YELLOW, 7),
            t(11, TileColor.BLACK, 9), t(12, TileColor.BLACK, 10), t(13, TileColor.BLACK, 11), t(14, TileColor.BLACK, 12)
        )
        assertNull(OkeyHandValidator.validateWinningHand(hand, TileColor.YELLOW, 9))
    }

    @Test
    fun realOkeyWildcardAndFakeJokerBehavior() {
        // Okey is Red 6. Fake Joker acts ONLY as Red 6; Real Red 6 acts as wildcard.
        val validWithFakeAsRed6 = listOf(
            t(1, TileColor.RED, 4), t(2, TileColor.RED, 5), fake(104), // Fake acts as Red 6!
            t(3, TileColor.BLUE, 1), t(4, TileColor.BLUE, 2), t(5, TileColor.RED, 6), // Real Okey acts as Blue 3!
            t(6, TileColor.BLACK, 10), t(7, TileColor.BLUE, 10), t(8, TileColor.YELLOW, 10), t(9, TileColor.RED, 10),
            t(10, TileColor.YELLOW, 2), t(11, TileColor.YELLOW, 3), t(12, TileColor.YELLOW, 4), t(13, TileColor.YELLOW, 5)
        )
        assertEquals(WinType.STANDARD, OkeyHandValidator.validateWinningHand(validWithFakeAsRed6, TileColor.RED, 6))

        // Fake Joker CANNOT act as Blue 3!
        val invalidFakeAsWildcard = listOf(
            t(1, TileColor.RED, 4), t(2, TileColor.RED, 5), t(3, TileColor.RED, 7),
            t(4, TileColor.BLUE, 1), t(5, TileColor.BLUE, 2), fake(104), // Fake cannot fill Blue 3!
            t(6, TileColor.BLACK, 10), t(7, TileColor.BLUE, 10), t(8, TileColor.YELLOW, 10), t(9, TileColor.RED, 10),
            t(10, TileColor.YELLOW, 2), t(11, TileColor.YELLOW, 3), t(12, TileColor.YELLOW, 4), t(13, TileColor.YELLOW, 5)
        )
        assertNull(OkeyHandValidator.validateWinningHand(invalidFakeAsWildcard, TileColor.RED, 6))
    }

    @Test
    fun sevenPairsAndOkeyDiscardDetection() {
        // Okey is Blue 11
        val hand15 = listOf(
            t(1, TileColor.RED, 2), t(2, TileColor.RED, 2),
            t(3, TileColor.BLACK, 5), t(4, TileColor.BLACK, 5),
            t(5, TileColor.BLUE, 8), t(6, TileColor.BLUE, 8),
            t(7, TileColor.YELLOW, 12), t(8, TileColor.YELLOW, 12),
            t(9, TileColor.RED, 9), t(10, TileColor.RED, 9),
            t(11, TileColor.BLACK, 1), t(12, TileColor.BLACK, 1),
            t(13, TileColor.YELLOW, 4), t(14, TileColor.YELLOW, 4),
            t(15, TileColor.BLUE, 11) // Real Okey as 15th tile!
        )
        val wins = OkeyHandValidator.findWinningDiscards(hand15, TileColor.BLUE, 11)
        assertTrue(wins.any { it.first.id == 15 && it.second == WinType.OKEY_DISCARD })
    }

    @Test
    fun engineDealAndBotTurnsRunCleanly() {
        val engine = OkeyEngine(Random(42))
        val bot = OkeyBot()
        val seats = listOf(
            LobbySeat(0, "Host", SeatType.HUMAN_HOST, true),
            LobbySeat(1, "Bot 1", SeatType.BOT, true),
            LobbySeat(2, "Bot 2", SeatType.BOT, true),
            LobbySeat(3, "Bot 3", SeatType.BOT, true)
        )
        engine.startNewMatch(seats, startingScore = 20, matchNumber = 1)

        assertEquals(15, engine.getRackTiles(0).size)
        assertEquals(14, engine.getRackTiles(1).size)
        assertEquals(14, engine.getRackTiles(2).size)
        assertEquals(14, engine.getRackTiles(3).size)
        assertEquals(48, engine.getDrawPileCount())

        // Simulate 20 turns
        repeat(20) {
            if (engine.phase == TurnPhase.ROUND_OVER || engine.phase == TurnPhase.MATCH_OVER) return@repeat
            val seat = engine.currentTurnSeat
            if (engine.phase == TurnPhase.WAITING_DRAW) {
                val takeLeft = bot.shouldDrawFromLeftDiscard(
                    engine.getRackTiles(seat),
                    engine.getLeftDiscardTop(seat),
                    engine.okeyColor,
                    engine.okeyNumber
                )
                if (takeLeft) assertTrue(engine.drawFromLeftDiscard(seat).isSuccess)
                else assertTrue(engine.drawFromPile(seat).isSuccess)
            }
            if (engine.phase == TurnPhase.WAITING_DISCARD) {
                val decision = bot.chooseDiscardOrFinish(
                    engine.getRackTiles(seat),
                    engine.okeyColor,
                    engine.okeyNumber
                )
                if (decision.shouldFinish) {
                    assertTrue(engine.finishWithTile(seat, decision.tile.id).isSuccess)
                } else {
                    assertTrue(engine.discardTile(seat, decision.tile.id).isSuccess)
                }
            }
        }
        assertNotNull(engine.projectViewForSeat(0))
    }
}

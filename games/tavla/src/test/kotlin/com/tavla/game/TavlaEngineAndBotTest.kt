package com.tavla.game

import com.tavla.game.bluetooth.ClientActionDto
import com.tavla.game.bluetooth.WireJson
import com.tavla.game.bluetooth.WirePacket
import com.tavla.game.bot.TavlaBot
import com.tavla.game.engine.BoardSnapshot
import com.tavla.game.engine.TavlaEngine
import com.tavla.game.engine.TavlaMoveGenerator
import com.tavla.game.model.BAR_POINT
import com.tavla.game.model.BEAR_OFF_POINT
import com.tavla.game.model.CheckerColor
import com.tavla.game.model.DiceRollInfo
import com.tavla.game.model.LobbySeat
import com.tavla.game.model.SeatType
import com.tavla.game.model.TurnPhase
import com.tavla.game.model.WinType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TavlaEngineAndBotTest {

    private fun sampleSeats(): List<LobbySeat> = listOf(
        LobbySeat(0, "Eren", CheckerColor.WHITE, SeatType.HOST_HUMAN),
        LobbySeat(1, "Friend", CheckerColor.BLACK, SeatType.BLUETOOTH_HUMAN, clientAddress = "AA:BB:CC:DD:EE:02")
    )

    @Test
    fun initialSetupHas15CheckersAnd167PipsPerSide() {
        val engine = TavlaEngine(Random(42))
        engine.startNewMatch(sampleSeats(), targetMatchScore = 5)

        val view = engine.buildViewForSeat(0)
        assertEquals(2, view.players.size)
        assertEquals(167, view.players[0].pipCount)
        assertEquals(167, view.players[1].pipCount)
        assertEquals("Düşeş!", DiceRollInfo.calloutFor(6, 6))
        assertEquals("Şeş Beş", DiceRollInfo.calloutFor(5, 6))
    }

    @Test
    fun barEntryAndHittingBlotsAndUndoStepWorkCleanly() {
        val engine = TavlaEngine(Random(7))
        engine.startNewMatch(sampleSeats())

        // Custom board: White has 1 checker on Bar + 14 in home; Black has a blot at 22 (-1) and a Kapı at 20 (-2)
        val pts = IntArray(24)
        pts[6 - 1] = 14
        pts[22 - 1] = -1 // White die 3 enters at 25 - 3 = 22 (hits Black blot!)
        pts[20 - 1] = -2 // White die 5 blocked at 25 - 5 = 20 (Black Kapı!)
        pts[1 - 1] = -12
        engine.setBoardForTesting(
            BoardSnapshot(points = pts, whiteBar = 1, blackBar = 0, whiteBorneOff = 0, blackBorneOff = 0),
            turnSeat = 0
        )

        engine.rollDice(0, forcedDice = 5 to 3)
        val firstSteps = engine.getLegalSteps()
        // Must enter from BAR_POINT; 20 is blocked by -2, so ONLY BAR -> 22 (die 3, hitsBlot = true) is legal!
        assertEquals(1, firstSteps.size)
        assertEquals(BAR_POINT, firstSteps.first().fromPoint)
        assertEquals(22, firstSteps.first().toPoint)
        assertTrue(firstSteps.first().hitsBlot)

        // Apply BAR -> 22
        assertTrue(engine.applyStep(0, BAR_POINT, 22) is TavlaEngine.ActionResult.Success)
        assertEquals(0, engine.board.whiteBar)
        assertEquals(1, engine.board.blackBar)

        // Test mid-turn Undo before playing the remaining 5 die!
        assertTrue(engine.undoLastStep(0) is TavlaEngine.ActionResult.Success)
        assertEquals(1, engine.board.whiteBar)
        assertEquals(0, engine.board.blackBar)
    }

    @Test
    fun enforcesHigherDieWhenOnlyOneDieCanBePlayed() {
        val engine = TavlaEngine(Random(19))
        engine.startNewMatch(sampleSeats())

        // White has 1 checker at 24 (all others borne off = 14? Wait: keep 14 on point 1 blocked? Let's block!)
        // Put 1 White checker at 24; Black blocks 18 (-2) and 16 (-2) so after 24->21 (3) or 24->19 (5),
        // the second move to 16 is blocked by Black (-2)! Only 1 die can be played total -> MUST play 5 (24 -> 19)!
        val pts = IntArray(24)
        pts[24 - 1] = 1
        pts[16 - 1] = -2 // Blocks combined 24 -> 21 -> 16 AND 24 -> 19 -> 16!
        pts[1 - 1] = -13 // Also blocks moving anything else; put remaining 14 White borne off? No, White isn't in home so can't bear off if we put 14 White on 2 blocked by nothing?
        // Put 14 White on point 2, and Black blocks nothing below 1 because White isn't all in home (checker at 24!),
        // and Black blocks... wait: from point 2, 2-3=-1 and 2-5=-3 (off board, illegal since checker at 24!).
        pts[2 - 1] = 14

        engine.setBoardForTesting(
            BoardSnapshot(points = pts, whiteBar = 0, blackBar = 0, whiteBorneOff = 0, blackBorneOff = 0),
            turnSeat = 0
        )

        engine.rollDice(0, forcedDice = 5 to 3)
        val legal = engine.getLegalSteps()
        // Neither 5 nor 3 allows playing both dice (since 24 - 8 = 16 is blocked, and point 2 cannot bear off while 24 is outside home)
        // Therefore, Higher Die Rule forces White to play 5 (24 -> 19), NOT 3 (24 -> 21)!
        assertEquals(1, legal.size)
        assertEquals(5, legal.first().dieUsed)
        assertEquals(19, legal.first().toPoint)
    }

    @Test
    fun bearingOffExactOvershootMarsAndKapaliMarsScoring() {
        val engine = TavlaEngine(Random(99))
        engine.startNewMatch(sampleSeats(), targetMatchScore = 5)

        // White has 1 checker left on point 3 (14 borne off). Black has 0 borne off AND 1 checker on Bar -> Kapalı Mars (3 pts)!
        val pts = IntArray(24)
        pts[3 - 1] = 1
        pts[20 - 1] = -14
        engine.setBoardForTesting(
            BoardSnapshot(points = pts, whiteBar = 0, blackBar = 1, whiteBorneOff = 14, blackBorneOff = 0),
            turnSeat = 0
        )

        // White rolls 6-2: overshoot 6 from point 3 (highest occupied = 3 < 6) bears off final checker!
        engine.rollDice(0, forcedDice = 6 to 2)
        val steps = engine.getLegalSteps()
        assertTrue(steps.any { it.fromPoint == 3 && it.toPoint == BEAR_OFF_POINT && it.dieUsed == 6 })

        engine.applyStep(0, 3, BEAR_OFF_POINT, dieUsed = 6)
        assertEquals(TurnPhase.ROUND_OVER, engine.phase)
        val summary = engine.roundSummary
        assertNotNull(summary)
        assertEquals(WinType.KAPALI_MARS, summary!!.winType)
        assertEquals(3, summary.whiteScore)

        // Start Round 2 -> Winner (Seat 0) rolls first; win by Mars (2 pts) to reach 5 pts & clinch Match!
        assertTrue(engine.startNextRound() is TavlaEngine.ActionResult.Success)
        val ptsRound2 = IntArray(24)
        ptsRound2[4 - 1] = 1
        ptsRound2[20 - 1] = -15 // Black all in Black home, 0 borne off, none on bar/White home -> regular Mars (2 pts)!
        engine.setBoardForTesting(
            BoardSnapshot(points = ptsRound2, whiteBar = 0, blackBar = 0, whiteBorneOff = 14, blackBorneOff = 0),
            turnSeat = 0
        )
        engine.rollDice(0, forcedDice = 4 to 1)
        engine.applyStep(0, 4, BEAR_OFF_POINT, dieUsed = 4)

        assertEquals(TurnPhase.MATCH_OVER, engine.phase)
        assertEquals(WinType.MARS, engine.roundSummary!!.winType)
        assertEquals(5, engine.roundSummary!!.whiteScore)
        assertTrue(engine.roundSummary!!.isMatchFinished)
    }

    @Test
    fun twoBotsPlayCompleteTavlaRoundToFinishCleanly() {
        val botSeats = listOf(
            LobbySeat(0, "Bot White", CheckerColor.WHITE, SeatType.BOT),
            LobbySeat(1, "Bot Black", CheckerColor.BLACK, SeatType.BOT)
        )
        val engine = TavlaEngine(Random(2026))
        val bot = TavlaBot(Random(2026))
        engine.startNewMatch(botSeats, targetMatchScore = 1, startingSeat = 0)

        var safetyActions = 0
        while (!engine.isRoundOrMatchOver && safetyActions < 1500) {
            val seat = engine.currentTurnSeat
            when (val decision = bot.chooseNextAction(engine, seat)) {
                TavlaBot.BotDecision.RollDice -> engine.rollDice(seat)
                is TavlaBot.BotDecision.PlayStep ->
                    engine.applyStep(seat, decision.step.fromPoint, decision.step.toPoint, decision.step.dieUsed)
                TavlaBot.BotDecision.PassBlocked -> engine.passBlockedTurn(seat)
                null -> break
            }
            safetyActions++
        }

        assertTrue("Bot vs Bot Tavla round should finish cleanly within 1500 actions", engine.isRoundOrMatchOver)
        assertNotNull(engine.roundSummary)
        assertFalse(engine.buildViewForSeat(0).statusBanner.isBlank())
    }

    @Test
    fun bluetoothWireProtocolSerializesBoardViewAndClientActions() {
        val engine = TavlaEngine(Random(101))
        engine.startNewMatch(sampleSeats(), targetMatchScore = 5)
        engine.rollDice(0, forcedDice = 6 to 4)

        val clientView = engine.buildViewForSeat(1)
        val encoded = WireJson.encode(WirePacket.GameStateUpdate(clientView))
        val decoded = WireJson.decode(encoded) as WirePacket.GameStateUpdate
        assertEquals(1, decoded.view.mySeatIndex)
        assertEquals(24, decoded.view.points.size)
        assertEquals("Şeş Cihar", decoded.view.diceRoll?.turkishCallout)

        val movePacket = WireJson.encode(
            WirePacket.ActionRequest(ClientActionDto.MoveChecker(fromPoint = 24, toPoint = 18, dieUsed = 6))
        )
        val decodedMove = (WireJson.decode(movePacket) as WirePacket.ActionRequest).action as ClientActionDto.MoveChecker
        assertEquals(24, decodedMove.fromPoint)
        assertEquals(18, decodedMove.toPoint)
        assertEquals(6, decodedMove.dieUsed)
    }

    @Test
    fun compoundMultiDieMoveChainsAndQuickMoveWorkCleanly() {
        val engine = TavlaEngine(Random(77))
        engine.startNewMatch(sampleSeats(), targetMatchScore = 5)

        // Put a Black blot at 21 (-1), while 19 is empty (0).
        // When White moves 24 -> 16 with dice 5 and 3:
        // Route A: 24 -> 19 (5) -> 16 (3) hits 0 blots
        // Route B: 24 -> 21 (3, hits Black blot!) -> 16 (5) hits 1 blot!
        // Compound move generator should prefer Route B for (fromPoint=24, toPoint=16) so the blot at 21 is hit!
        val pts = BoardSnapshot.initialSetup().points.copyOf()
        pts[21 - 1] = -1
        pts[1 - 1] = -1
        engine.setBoardForTesting(
            BoardSnapshot(points = pts, whiteBar = 0, blackBar = 0, whiteBorneOff = 0, blackBorneOff = 0),
            turnSeat = 0
        )

        engine.rollDice(0, forcedDice = 5 to 3)
        val view = engine.buildViewForSeat(0)

        // Check quick move from 24 prefers hitting the Black blot at 21 (die 3) over non-hitting die 5 to 19!
        val quickFrom24 = TavlaMoveGenerator.chooseQuickMoveStep(view, fromPoint = 24)
        assertNotNull(quickFrom24)
        assertEquals(21, quickFrom24!!.toPoint)
        assertTrue(quickFrom24.hitsBlot)

        // Check compound 2-die option 24 -> 16 chooses 24 -> 21 -> 16 (hitting the blot at 21!)
        val compound24To16 = view.compoundMoves.firstOrNull { it.fromPoint == 24 && it.toPoint == 16 }
        assertNotNull(compound24To16)
        assertTrue(compound24To16!!.isMultiDie)
        assertTrue(compound24To16.hitsAnyBlot)
        assertEquals("3+5", compound24To16.badgeLabel)
        assertEquals(2, compound24To16.steps.size)
        assertEquals(21, compound24To16.steps[0].toPoint)
        assertEquals(16, compound24To16.steps[1].toPoint)

        // Execute the entire 2-die chain in one call via applyStepChain
        assertTrue(engine.applyStepChain(0, compound24To16.steps) is TavlaEngine.ActionResult.Success)
        assertEquals(1, engine.board.blackBar)
        assertEquals(1, engine.board.friendlyCount(CheckerColor.WHITE, 16))
        // Turn should automatically advance to Seat 1 (Black) after both dice are consumed!
        assertEquals(1, engine.currentTurnSeat)
        assertEquals(TurnPhase.WAITING_FOR_ROLL, engine.phase)
    }
}

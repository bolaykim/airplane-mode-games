package com.tavla.game.engine

import com.airplanemodegames.i18n.trText
import com.tavla.game.model.BAR_POINT
import com.tavla.game.model.BEAR_OFF_POINT
import com.tavla.game.model.CHECKERS_PER_PLAYER
import com.tavla.game.model.CheckerColor
import com.tavla.game.model.CheckerStep
import com.tavla.game.model.CompoundMoveOption
import com.tavla.game.model.DiceRollInfo
import com.tavla.game.model.LobbySeat
import com.tavla.game.model.PlayerGameView
import com.tavla.game.model.PublicPlayerInfo
import com.tavla.game.model.RoundResultSummary
import com.tavla.game.model.SeatType
import com.tavla.game.model.TurnPhase
import com.tavla.game.model.WinType
import kotlin.math.abs
import kotlin.random.Random

/**
 * Immutable board snapshot used for undo history, tree search, and AI evaluation.
 */
data class BoardSnapshot(
    val points: IntArray, // size 24: index 0..23 -> Point 1..24 (+White, -Black)
    val whiteBar: Int,
    val blackBar: Int,
    val whiteBorneOff: Int,
    val blackBorneOff: Int
) {
    fun barCount(color: CheckerColor): Int =
        if (color == CheckerColor.WHITE) whiteBar else blackBar

    fun borneOffCount(color: CheckerColor): Int =
        if (color == CheckerColor.WHITE) whiteBorneOff else blackBorneOff

    fun friendlyCount(color: CheckerColor, point: Int): Int {
        val raw = points[point - 1]
        return if (color == CheckerColor.WHITE) raw.coerceAtLeast(0) else (-raw).coerceAtLeast(0)
    }

    fun opponentCount(color: CheckerColor, point: Int): Int =
        friendlyCount(color.opponent(), point)

    fun canLand(color: CheckerColor, point: Int): Boolean =
        opponentCount(color, point) <= 1

    fun isOpponentBlot(color: CheckerColor, point: Int): Boolean =
        opponentCount(color, point) == 1

    fun allCheckersInHome(color: CheckerColor): Boolean {
        if (barCount(color) > 0) return false
        return if (color == CheckerColor.WHITE) {
            (7..24).all { friendlyCount(CheckerColor.WHITE, it) == 0 }
        } else {
            (1..18).all { friendlyCount(CheckerColor.BLACK, it) == 0 }
        }
    }

    /**
     * Highest home-board distance (1..6) still occupied by `color`.
     * Returns 0 if no friendly checkers are in home board.
     */
    fun maxHomeDistance(color: CheckerColor): Int {
        if (color == CheckerColor.WHITE) {
            for (p in 6 downTo 1) {
                if (friendlyCount(CheckerColor.WHITE, p) > 0) return p
            }
        } else {
            for (p in 19..24) {
                if (friendlyCount(CheckerColor.BLACK, p) > 0) return 25 - p
            }
        }
        return 0
    }

    fun pipCount(color: CheckerColor): Int {
        var total = barCount(color) * 25
        for (p in 1..24) {
            val count = friendlyCount(color, p)
            if (count > 0) {
                val dist = if (color == CheckerColor.WHITE) p else 25 - p
                total += count * dist
            }
        }
        return total
    }

    fun applyStep(color: CheckerColor, step: CheckerStep): BoardSnapshot {
        val nextPoints = points.copyOf()
        var wBar = whiteBar
        var bBar = blackBar
        var wOff = whiteBorneOff
        var bOff = blackBorneOff

        // 1. Remove moving checker from source
        if (step.fromPoint == BAR_POINT) {
            if (color == CheckerColor.WHITE) wBar-- else bBar--
        } else {
            val idx = step.fromPoint - 1
            if (color == CheckerColor.WHITE) nextPoints[idx]-- else nextPoints[idx]++
        }

        // 2. Place checker on destination or bear-off tray
        if (step.toPoint == BEAR_OFF_POINT) {
            if (color == CheckerColor.WHITE) wOff++ else bOff++
        } else {
            val destIdx = step.toPoint - 1
            if (color == CheckerColor.WHITE) {
                if (nextPoints[destIdx] == -1) {
                    // Hit Black blot -> send to Black Bar
                    nextPoints[destIdx] = 1
                    bBar++
                } else {
                    nextPoints[destIdx]++
                }
            } else {
                if (nextPoints[destIdx] == 1) {
                    // Hit White blot -> send to White Bar
                    nextPoints[destIdx] = -1
                    wBar++
                } else {
                    nextPoints[destIdx]--
                }
            }
        }

        return BoardSnapshot(
            points = nextPoints,
            whiteBar = wBar,
            blackBar = bBar,
            whiteBorneOff = wOff,
            blackBorneOff = bOff
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BoardSnapshot) return false
        return whiteBar == other.whiteBar &&
            blackBar == other.blackBar &&
            whiteBorneOff == other.whiteBorneOff &&
            blackBorneOff == other.blackBorneOff &&
            points.contentEquals(other.points)
    }

    override fun hashCode(): Int {
        var result = points.contentHashCode()
        result = 31 * result + whiteBar
        result = 31 * result + blackBar
        result = 31 * result + whiteBorneOff
        result = 31 * result + blackBorneOff
        return result
    }

    companion object {
        /**
         * Standard Turkish Tavla / Backgammon starting layout:
         * - White (moves 24 -> 1): 2@24, 5@13, 3@8, 5@6
         * - Black (moves 1 -> 24): 2@1, 5@12, 3@17, 5@19
         */
        fun initialSetup(): BoardSnapshot {
            val pts = IntArray(24)
            // White (+N)
            pts[24 - 1] = 2
            pts[13 - 1] = 5
            pts[8 - 1] = 3
            pts[6 - 1] = 5
            // Black (-N)
            pts[1 - 1] = -2
            pts[12 - 1] = -5
            pts[17 - 1] = -3
            pts[19 - 1] = -5
            return BoardSnapshot(
                points = pts,
                whiteBar = 0,
                blackBar = 0,
                whiteBorneOff = 0,
                blackBorneOff = 0
            )
        }
    }
}

/**
 * Pure rule helper functions shared by TavlaEngine and TavlaBot.
 */
object TavlaMoveGenerator {

    private data class MemoKey(
        val board: BoardSnapshot,
        val dice: List<Int>
    )

    fun rawStepsForDie(board: BoardSnapshot, color: CheckerColor, die: Int): List<CheckerStep> {
        if (board.borneOffCount(color) >= CHECKERS_PER_PLAYER) return emptyList()

        // Rule 1: Must enter all checkers from the Bar before moving any board checker
        if (board.barCount(color) > 0) {
            val entryPoint = if (color == CheckerColor.WHITE) 25 - die else die
            return if (board.canLand(color, entryPoint)) {
                listOf(
                    CheckerStep(
                        fromPoint = BAR_POINT,
                        toPoint = entryPoint,
                        dieUsed = die,
                        hitsBlot = board.isOpponentBlot(color, entryPoint)
                    )
                )
            } else {
                emptyList()
            }
        }

        val canBearOff = board.allCheckersInHome(color)
        val maxHomeDist = if (canBearOff) board.maxHomeDistance(color) else 0
        val moves = ArrayList<CheckerStep>(8)

        val pointOrder = if (color == CheckerColor.WHITE) (24 downTo 1) else (1..24)
        for (p in pointOrder) {
            if (board.friendlyCount(color, p) <= 0) continue
            val dest = if (color == CheckerColor.WHITE) p - die else p + die
            if (dest in 1..24) {
                if (board.canLand(color, dest)) {
                    moves.add(
                        CheckerStep(
                            fromPoint = p,
                            toPoint = dest,
                            dieUsed = die,
                            hitsBlot = board.isOpponentBlot(color, dest)
                        )
                    )
                }
            } else if (canBearOff) {
                val dist = if (color == CheckerColor.WHITE) p else 25 - p
                if (dist == die || (dist < die && maxHomeDist == dist)) {
                    moves.add(
                        CheckerStep(
                            fromPoint = p,
                            toPoint = BEAR_OFF_POINT,
                            dieUsed = die,
                            hitsBlot = false
                        )
                    )
                }
            }
        }
        return moves
    }

    /**
     * Computes legal next single-die steps from `board` with `remainingDice` enforcing:
     * 1. Maximum number of dice must be played (or immediate 15th checker win).
     * 2. If two distinct dice remain and only 1 die can be played in total, the higher die MUST be played if possible.
     */
    fun computeLegalNextSteps(
        board: BoardSnapshot,
        color: CheckerColor,
        remainingDice: List<Int>
    ): List<CheckerStep> {
        if (remainingDice.isEmpty() || board.borneOffCount(color) >= CHECKERS_PER_PLAYER) {
            return emptyList()
        }

        val sortedDice = remainingDice.sortedDescending()
        val memo = HashMap<MemoKey, Int>()

        fun maxDepthFrom(b: BoardSnapshot, diceLeft: List<Int>): Int {
            if (b.borneOffCount(color) >= CHECKERS_PER_PLAYER) {
                // Bearing off final checker wins immediately — always maximally valid
                return diceLeft.size + 10
            }
            if (diceLeft.isEmpty()) return 0
            val key = MemoKey(b, diceLeft)
            memo[key]?.let { return it }

            var best = 0
            for (die in diceLeft.distinct()) {
                val steps = rawStepsForDie(b, color, die)
                if (steps.isNotEmpty()) {
                    val nextDice = removeOneDie(diceLeft, die)
                    for (step in steps) {
                        val after = b.applyStep(color, step)
                        val score = if (after.borneOffCount(color) >= CHECKERS_PER_PLAYER) {
                            diceLeft.size + 10
                        } else {
                            1 + maxDepthFrom(after, nextDice)
                        }
                        if (score > best) best = score
                    }
                }
            }
            memo[key] = best
            return best
        }

        data class ScoredStep(val step: CheckerStep, val totalReach: Int)

        val candidates = ArrayList<ScoredStep>()
        for (die in sortedDice.distinct()) {
            val nextDice = removeOneDie(sortedDice, die)
            for (step in rawStepsForDie(board, color, die)) {
                val after = board.applyStep(color, step)
                val reach = if (after.borneOffCount(color) >= CHECKERS_PER_PLAYER) {
                    sortedDice.size + 10
                } else {
                    1 + maxDepthFrom(after, nextDice)
                }
                candidates.add(ScoredStep(step, reach))
            }
        }

        if (candidates.isEmpty()) return emptyList()

        val maxReach = candidates.maxOf { it.totalReach }
        var filtered = candidates.filter { it.totalReach == maxReach }.map { it.step }

        // Higher-die rule: when 2 different dice are available and maxReach == 1, must play higher die if possible
        val distinctDice = sortedDice.distinct()
        if (distinctDice.size == 2 && maxReach == 1) {
            val highDie = distinctDice.max()
            val highDieMoves = filtered.filter { it.dieUsed == highDie }
            if (highDieMoves.isNotEmpty()) {
                filtered = highDieMoves
            }
        }

        return filtered
    }

    /**
     * Enumerates all legal full-turn sequences `(steps, resultingBoard)` deduplicated by resulting BoardSnapshot
     * so TavlaBot can pick the strongest strategic full turn.
     */
    fun generateLegalFullTurns(
        startBoard: BoardSnapshot,
        color: CheckerColor,
        remainingDice: List<Int>
    ): List<Pair<List<CheckerStep>, BoardSnapshot>> {
        val resultsByBoard = LinkedHashMap<BoardSnapshot, List<CheckerStep>>()
        val visitedStates = HashSet<MemoKey>()

        fun dfs(b: BoardSnapshot, diceLeft: List<Int>, path: List<CheckerStep>) {
            val stateKey = MemoKey(b, diceLeft.sortedDescending())
            if (!visitedStates.add(stateKey)) return

            val nextSteps = computeLegalNextSteps(b, color, diceLeft)
            if (nextSteps.isEmpty() || b.borneOffCount(color) >= CHECKERS_PER_PLAYER) {
                if (path.isNotEmpty() && !resultsByBoard.containsKey(b)) {
                    resultsByBoard[b] = path
                }
                return
            }

            for (step in nextSteps) {
                val after = b.applyStep(color, step)
                val nextDice = removeOneDie(diceLeft, step.dieUsed)
                dfs(after, nextDice, path + step)
            }
        }

        dfs(startBoard, remainingDice, emptyList())
        return resultsByBoard.entries.map { (board, steps) -> steps to board }
    }

    /**
     * Computes all legal single-die AND multi-die combined move chains for a single checker.
     *
     * For example, with dice 5 and 3 and a checker on 24:
     * - Single-die options: 24 -> 19 (5), 24 -> 21 (3)
     * - Combined 2-die option: 24 -> 16 (5+3), automatically choosing the intermediate route that hits a blot if any!
     * With doubles (e.g. 4-4-4-4), generates 1-die, 2-die (4+4), 3-die (4+4+4), and 4-die (4+4+4+4) options.
     */
    fun computeCompoundMoveOptions(
        startBoard: BoardSnapshot,
        color: CheckerColor,
        remainingDice: List<Int>
    ): List<CompoundMoveOption> {
        val firstSteps = computeLegalNextSteps(startBoard, color, remainingDice)
        if (firstSteps.isEmpty()) return emptyList()

        val allChains = ArrayList<CompoundMoveOption>()

        fun extendChain(
            originPoint: Int,
            currentPoint: Int,
            currentBoard: BoardSnapshot,
            diceLeft: List<Int>,
            chainSoFar: List<CheckerStep>
        ) {
            allChains.add(
                CompoundMoveOption(
                    fromPoint = originPoint,
                    toPoint = currentPoint,
                    steps = chainSoFar,
                    diceUsed = chainSoFar.map { it.dieUsed },
                    hitsAnyBlot = chainSoFar.any { it.hitsBlot }
                )
            )

            // Cannot continue moving a checker once it has been borne off
            if (currentPoint == BEAR_OFF_POINT || diceLeft.isEmpty()) return
            if (currentBoard.borneOffCount(color) >= CHECKERS_PER_PLAYER) return

            val nextLegal = computeLegalNextSteps(currentBoard, color, diceLeft)
                .filter { it.fromPoint == currentPoint }

            for (nextStep in nextLegal) {
                val after = currentBoard.applyStep(color, nextStep)
                val nextDice = removeOneDie(diceLeft, nextStep.dieUsed)
                extendChain(
                    originPoint = originPoint,
                    currentPoint = nextStep.toPoint,
                    currentBoard = after,
                    diceLeft = nextDice,
                    chainSoFar = chainSoFar + nextStep
                )
            }
        }

        for (step in firstSteps) {
            val after = startBoard.applyStep(color, step)
            val nextDice = removeOneDie(remainingDice, step.dieUsed)
            extendChain(
                originPoint = step.fromPoint,
                currentPoint = step.toPoint,
                currentBoard = after,
                diceLeft = nextDice,
                chainSoFar = listOf(step)
            )
        }

        // Deduplicate by (fromPoint, toPoint):
        // 1. Prefer fewer dice used (e.g., 1-die bear-off over 2-die bear-off to BEAR_OFF_POINT)
        // 2. Prefer route that hits the most opponent blots on intermediate/final points
        // 3. Prefer playing the higher die first
        return allChains
            .groupBy { it.fromPoint to it.toPoint }
            .values
            .map { candidates ->
                candidates.sortedWith(
                    compareBy<CompoundMoveOption> { it.steps.size }
                        .thenByDescending { opt -> opt.steps.count { it.hitsBlot } }
                        .thenByDescending { opt -> opt.steps.first().dieUsed }
                ).first()
            }
    }

    /**
     * Picks the best/obvious single-die move from `fromPoint` for Double-Tap Quick Move:
     * 1. Bearing off (toPoint == BEAR_OFF_POINT)
     * 2. Hitting an opponent blot (hitsBlot == true)
     * 3. Making a new Kapı (landing on a friendly single blot)
     * 4. Playing the highest available die from `fromPoint`.
     */
    fun chooseQuickMoveStep(
        board: BoardSnapshot,
        color: CheckerColor,
        legalSteps: List<CheckerStep>,
        fromPoint: Int
    ): CheckerStep? {
        val candidates = legalSteps.filter { it.fromPoint == fromPoint }
        if (candidates.isEmpty()) return null
        return candidates.sortedWith(
            compareByDescending<CheckerStep> { it.toPoint == BEAR_OFF_POINT }
                .thenByDescending { it.hitsBlot }
                .thenByDescending { step ->
                    step.toPoint in 1..24 && board.friendlyCount(color, step.toPoint) == 1
                }
                .thenByDescending { it.dieUsed }
        ).first()
    }

    fun chooseQuickMoveStep(
        view: PlayerGameView,
        fromPoint: Int
    ): CheckerStep? {
        val color = CheckerColor.forSeat(view.currentTurnSeat)
        val candidates = view.legalSteps.filter { it.fromPoint == fromPoint }
        if (candidates.isEmpty()) return null
        return candidates.sortedWith(
            compareByDescending<CheckerStep> { it.toPoint == BEAR_OFF_POINT }
                .thenByDescending { it.hitsBlot }
                .thenByDescending { step ->
                    if (step.toPoint in 1..24) {
                        val raw = view.points[step.toPoint - 1]
                        val friendly = if (color == CheckerColor.WHITE) raw else -raw
                        friendly == 1
                    } else {
                        false
                    }
                }
                .thenByDescending { it.dieUsed }
        ).first()
    }

    fun removeOneDie(dice: List<Int>, die: Int): List<Int> {
        val idx = dice.indexOf(die)
        if (idx < 0) return dice
        return dice.filterIndexed { i, _ -> i != idx }
    }
}

/**
 * Authoritative Turkish Tavla match & board engine.
 */
class TavlaEngine(
    private val random: Random = Random.Default
) {
    class SeatState(
        val seatIndex: Int,
        var name: String,
        val color: CheckerColor,
        var seatType: SeatType,
        var clientAddress: String? = null,
        var isConnected: Boolean = true,
        var matchScore: Int = 0
    ) {
        val isBot: Boolean
            get() = seatType == SeatType.BOT
    }

    private data class UndoEntry(
        val boardBefore: BoardSnapshot,
        val remainingDiceBefore: List<Int>,
        val usedDiceBefore: List<Int>,
        val stepTaken: CheckerStep
    )

    sealed interface ActionResult {
        data object Success : ActionResult
        data class Invalid(val reason: String) : ActionResult
    }

    private val seats = mutableListOf<SeatState>()
    private var isPassAndPlay: Boolean = false

    var targetScore: Int = 5
        private set

    var roundNumber: Int = 1
        private set

    var phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL
        private set

    var currentTurnSeat: Int = 0
        private set

    var board: BoardSnapshot = BoardSnapshot.initialSetup()
        private set

    var currentDice: DiceRollInfo? = null
        private set

    private val undoStack = ArrayList<UndoEntry>()
    private var currentTurnSteps = ArrayList<CheckerStep>()
    var lastCompletedTurnSteps: List<CheckerStep> = emptyList()
        private set

    var statusBanner: String = trText(
        "Tap Roll to start!",
        "Başlamak için Zar At'a dokunun!",
        "Tippe auf Würfeln, um zu starten!",
        "Appuyez sur Lancer pour commencer !",
        "¡Pulsa Tirar para empezar!",
        "点击掷骰开始！"
    )
        private set

    var roundSummary: RoundResultSummary? = null
        private set

    val isRoundOrMatchOver: Boolean
        get() = phase == TurnPhase.ROUND_OVER || phase == TurnPhase.MATCH_OVER

    fun getSeats(): List<SeatState> = seats

    fun startNewMatch(
        lobbySeats: List<LobbySeat>,
        targetMatchScore: Int = 5,
        startingSeat: Int = 0,
        passAndPlay: Boolean = false
    ) {
        require(lobbySeats.size == 2) { "Tavla requires exactly 2 seats (White & Black)." }
        seats.clear()
        lobbySeats.sortedBy { it.seatIndex }.forEach { ls ->
            seats.add(
                SeatState(
                    seatIndex = ls.seatIndex,
                    name = ls.name,
                    color = CheckerColor.forSeat(ls.seatIndex),
                    seatType = ls.seatType,
                    clientAddress = ls.clientAddress,
                    isConnected = ls.isConnected,
                    matchScore = 0
                )
            )
        }
        isPassAndPlay = passAndPlay
        targetScore = targetMatchScore.coerceIn(1, 15)
        roundNumber = 1
        setupRound(openerSeat = startingSeat.mod(2))
    }

    fun startNextRound(): ActionResult {
        if (phase != TurnPhase.ROUND_OVER) {
            return ActionResult.Invalid(
                trText(
                    "Current round is not awaiting next round.",
                    "Mevcut el henüz bitmedi.",
                    "Die aktuelle Runde ist noch nicht beendet.",
                    "La manche actuelle n'est pas encore terminée.",
                    "La ronda actual aún no ha terminado.",
                    "当前局尚未结束。"
                )
            )
        }
        val opener = roundSummary?.winnerSeat ?: 0
        roundNumber++
        setupRound(openerSeat = opener)
        return ActionResult.Success
    }

    private fun setupRound(openerSeat: Int) {
        board = BoardSnapshot.initialSetup()
        currentTurnSeat = openerSeat
        phase = TurnPhase.WAITING_FOR_ROLL
        currentDice = null
        undoStack.clear()
        currentTurnSteps.clear()
        lastCompletedTurnSteps = emptyList()
        roundSummary = null
        val opener = seats[currentTurnSeat]
        val colorLbl = opener.color.localizedLabel
        statusBanner = trText(
            "Round $roundNumber • ${opener.name} ($colorLbl) rolls first!",
            "El $roundNumber • İlk zarı ${opener.name} ($colorLbl) atıyor!",
            "Runde $roundNumber • ${opener.name} ($colorLbl) würfelt zuerst!",
            "Manche $roundNumber • ${opener.name} ($colorLbl) lance en premier !",
            "Ronda $roundNumber • ¡${opener.name} ($colorLbl) tira primero!",
            "第 $roundNumber 局 • ${opener.name}（$colorLbl）先掷骰！"
        )
    }

    /**
     * Allows deterministic dice injection in tests via `forcedDice`, or fair 1..6 random roll in live games.
     */
    fun rollDice(seatIndex: Int, forcedDice: Pair<Int, Int>? = null): ActionResult {
        if (seatIndex != currentTurnSeat) {
            return ActionResult.Invalid(
                trText(
                    "Wait for your turn to roll!",
                    "Zar atmak için sıranızı bekleyin!",
                    "Warte, bis du mit Würfeln dran bist!",
                    "Attendez votre tour pour lancer les dés !",
                    "¡Espera tu turno para tirar!",
                    "请等待轮到你再掷骰！"
                )
            )
        }
        if (phase != TurnPhase.WAITING_FOR_ROLL) {
            return ActionResult.Invalid(
                trText(
                    "Dice have already been rolled this turn.",
                    "Bu turda zar zaten atıldı.",
                    "In diesem Zug wurde bereits gewürfelt.",
                    "Les dés ont déjà été lancés ce tour-ci.",
                    "Ya se han tirado los dados en este turno.",
                    "本回合已经掷过骰子。"
                )
            )
        }

        val d1 = forcedDice?.first?.coerceIn(1, 6) ?: random.nextInt(1, 7)
        val d2 = forcedDice?.second?.coerceIn(1, 6) ?: random.nextInt(1, 7)
        val initialDice = if (d1 == d2) listOf(d1, d1, d1, d1) else listOf(maxOf(d1, d2), minOf(d1, d2))
        val callout = DiceRollInfo.calloutFor(d1, d2)
        val diceObj = DiceRollInfo(
            die1 = d1,
            die2 = d2,
            turkishCallout = callout,
            remainingDice = initialDice,
            usedDice = emptyList()
        )
        currentDice = diceObj
        undoStack.clear()
        currentTurnSteps.clear()

        val player = seats[seatIndex]
        val legal = TavlaMoveGenerator.computeLegalNextSteps(board, player.color, initialDice)
        val locCall = diceObj.localizedCallout()
        if (legal.isEmpty()) {
            phase = TurnPhase.BLOCKED_NO_MOVES
            statusBanner = trText(
                "🎲 $d1-$d2 ($locCall) — Blocked! ${player.name} has no legal moves.",
                "🎲 $d1-$d2 ($callout) — Gele! ${player.name} için geçerli hamle yok.",
                "🎲 $d1-$d2 ($locCall) — Blockiert! ${player.name} hat keinen gültigen Zug.",
                "🎲 $d1-$d2 ($locCall) — Bloqué ! ${player.name} n'a aucun coup légal.",
                "🎲 $d1-$d2 ($locCall) — ¡Bloqueado! ${player.name} no tiene jugadas legales.",
                "🎲 $d1-$d2 ($locCall) — 无路可走！${player.name} 没有合法步数。"
            )
        } else {
            phase = TurnPhase.MOVING
            val moveWord = if (d1 == d2) {
                trText("4 moves!", "4 hamle!", "4 Züge!", "4 coups !", "¡4 movimientos!", "4 步！")
            } else {
                trText(
                    "${initialDice.size} dice",
                    "${initialDice.size} zar",
                    "${initialDice.size} Würfel",
                    "${initialDice.size} dés",
                    "${initialDice.size} dados",
                    "${initialDice.size} 颗骰子"
                )
            }
            statusBanner = trText(
                "🎲 $d1-$d2 • $locCall ($moveWord) — ${player.name}'s move",
                "🎲 $d1-$d2 • $callout ($moveWord) — Hamle: ${player.name}",
                "🎲 $d1-$d2 • $locCall ($moveWord) — ${player.name} am Zug",
                "🎲 $d1-$d2 • $locCall ($moveWord) — À ${player.name} de jouer",
                "🎲 $d1-$d2 • $locCall ($moveWord) — Turno de ${player.name}",
                "🎲 $d1-$d2 • $locCall（$moveWord）— 轮到 ${player.name} 走棋"
            )
        }
        return ActionResult.Success
    }

    fun getLegalSteps(): List<CheckerStep> {
        if (phase != TurnPhase.MOVING) return emptyList()
        val dice = currentDice?.remainingDice ?: return emptyList()
        val color = seats.getOrNull(currentTurnSeat)?.color ?: return emptyList()
        return TavlaMoveGenerator.computeLegalNextSteps(board, color, dice)
    }

    fun getCompoundMoveOptions(): List<CompoundMoveOption> {
        if (phase != TurnPhase.MOVING) return emptyList()
        val dice = currentDice?.remainingDice ?: return emptyList()
        val color = seats.getOrNull(currentTurnSeat)?.color ?: return emptyList()
        return TavlaMoveGenerator.computeCompoundMoveOptions(board, color, dice)
    }

    fun applyStepChain(seatIndex: Int, steps: List<CheckerStep>): ActionResult {
        if (steps.isEmpty()) {
            return ActionResult.Invalid(
                trText(
                    "No checker steps provided.",
                    "Pul hamlesi belirtilmedi.",
                    "Keine Zugschritte angegeben.",
                    "Aucun déplacement indiqué.",
                    "No se indicaron movimientos.",
                    "未提供走棋步骤。"
                )
            )
        }
        for (step in steps) {
            if (phase != TurnPhase.MOVING || currentTurnSeat != seatIndex) break
            val res = applyStep(
                seatIndex = seatIndex,
                fromPoint = step.fromPoint,
                toPoint = step.toPoint,
                dieUsed = step.dieUsed
            )
            if (res is ActionResult.Invalid) {
                return res
            }
        }
        return ActionResult.Success
    }

    fun applyStep(seatIndex: Int, fromPoint: Int, toPoint: Int, dieUsed: Int? = null): ActionResult {
        if (seatIndex != currentTurnSeat) {
            return ActionResult.Invalid(
                trText(
                    "Wait for your turn!",
                    "Sıranızı bekleyin!",
                    "Warte auf deinen Zug!",
                    "Attendez votre tour !",
                    "¡Espera tu turno!",
                    "请等待你的回合！"
                )
            )
        }
        if (phase != TurnPhase.MOVING) {
            return ActionResult.Invalid(
                trText(
                    "Roll the dice first!",
                    "Önce zar atın!",
                    "Würfle zuerst!",
                    "Lancez d'abord les dés !",
                    "¡Tira los dados primero!",
                    "请先掷骰子！"
                )
            )
        }

        val legal = getLegalSteps()
        val chosen = legal.firstOrNull { step ->
            step.fromPoint == fromPoint &&
                step.toPoint == toPoint &&
                (dieUsed == null || step.dieUsed == dieUsed)
        } ?: return ActionResult.Invalid(
            trText(
                "That checker move isn't legal with your remaining dice.",
                "Bu hamle kalan zarlarla geçerli değil.",
                "Dieser Zug ist mit den verbleibenden Würfeln nicht gültig.",
                "Ce déplacement n'est pas valide avec vos dés restants.",
                "Ese movimiento no es legal con tus dados restantes.",
                "当前剩余骰子无法执行该步走棋。"
            )
        )

        val diceInfo = currentDice ?: return ActionResult.Invalid(
            trText(
                "No active dice.",
                "Aktif zar yok.",
                "Keine aktiven Würfel.",
                "Aucun dé actif.",
                "No hay dados activos.",
                "当前没有可用骰子。"
            )
        )
        val player = seats[seatIndex]

        undoStack.add(
            UndoEntry(
                boardBefore = board,
                remainingDiceBefore = diceInfo.remainingDice,
                usedDiceBefore = diceInfo.usedDice,
                stepTaken = chosen
            )
        )

        board = board.applyStep(player.color, chosen)
        currentTurnSteps.add(chosen)

        val nextRemaining = TavlaMoveGenerator.removeOneDie(diceInfo.remainingDice, chosen.dieUsed)
        val nextUsed = diceInfo.usedDice + chosen.dieUsed
        currentDice = diceInfo.copy(
            remainingDice = nextRemaining,
            usedDice = nextUsed
        )

        // Check if 15th checker was borne off!
        if (board.borneOffCount(player.color) >= CHECKERS_PER_PLAYER) {
            concludeRound(winnerSeat = seatIndex)
            return ActionResult.Success
        }

        // Check if more legal moves remain in this turn
        val furtherSteps = TavlaMoveGenerator.computeLegalNextSteps(board, player.color, nextRemaining)
        if (furtherSteps.isEmpty()) {
            // Turn completes automatically!
            val hitNote = if (currentTurnSteps.any { it.hitsBlot }) {
                trText(
                    " 💥 Blot hit!",
                    " 💥 Pul kırıldı!",
                    " 💥 Stein geschlagen!",
                    " 💥 Pion battu !",
                    " 💥 ¡Ficha capturada!",
                    " 💥 击中对方单棋！"
                )
            } else ""
            finishTurn(
                summaryPrefix = trText(
                    "${player.name} played ${diceInfo.die1}-${diceInfo.die2}$hitNote.",
                    "${player.name} ${diceInfo.die1}-${diceInfo.die2} oynadı$hitNote.",
                    "${player.name} spielte ${diceInfo.die1}-${diceInfo.die2}$hitNote.",
                    "${player.name} a joué ${diceInfo.die1}-${diceInfo.die2}$hitNote.",
                    "${player.name} jugó ${diceInfo.die1}-${diceInfo.die2}$hitNote.",
                    "${player.name} 走完了 ${diceInfo.die1}-${diceInfo.die2}$hitNote。"
                )
            )
        } else {
            val hitNote = if (chosen.hitsBlot) {
                trText(
                    " 💥 Hit opponent blot!",
                    " 💥 Rakip pul kırıldı!",
                    " 💥 Gegnerischen Stein geschlagen!",
                    " 💥 Pion adverse battu !",
                    " 💥 ¡Ficha rival capturada!",
                    " 💥 击中对方单棋！"
                )
            } else ""
            val rem = nextRemaining.joinToString(", ")
            statusBanner = trText(
                "${player.name}: $rem left to play.$hitNote",
                "${player.name}: Oynanacak $rem kaldı.$hitNote",
                "${player.name}: Noch $rem zu spielen.$hitNote",
                "${player.name} : reste $rem à jouer.$hitNote",
                "${player.name}: queda $rem por jugar.$hitNote",
                "${player.name}：剩余点数 $rem。$hitNote"
            )
        }

        return ActionResult.Success
    }

    fun undoLastStep(seatIndex: Int): ActionResult {
        if (seatIndex != currentTurnSeat) {
            return ActionResult.Invalid(
                trText(
                    "Only the active player can undo.",
                    "Sadece sırası gelen oyuncu geri alabilir.",
                    "Nur der aktive Spieler kann rückgängig machen.",
                    "Seul le joueur actif peut annuler.",
                    "Solo el jugador activo puede deshacer.",
                    "只有当前行动玩家可以悔棋。"
                )
            )
        }
        if (phase != TurnPhase.MOVING || undoStack.isEmpty()) {
            return ActionResult.Invalid(
                trText(
                    "Nothing to undo.",
                    "Geri alınacak hamle yok.",
                    "Nichts zum Rückgängigmachen.",
                    "Rien à annuler.",
                    "Nada que deshacer.",
                    "没有可撤销的步数。"
                )
            )
        }
        val last = undoStack.removeAt(undoStack.lastIndex)
        if (currentTurnSteps.isNotEmpty()) {
            currentTurnSteps.removeAt(currentTurnSteps.lastIndex)
        }
        board = last.boardBefore
        currentDice = currentDice?.copy(
            remainingDice = last.remainingDiceBefore,
            usedDice = last.usedDiceBefore
        )
        val player = seats[seatIndex]
        val rem = last.remainingDiceBefore.joinToString(", ")
        statusBanner = trText(
            "↩ Undid step • ${player.name} to play ($rem)",
            "↩ Hamle geri alındı • Sıra: ${player.name} ($rem)",
            "↩ Zug rückgängig • ${player.name} am Zug ($rem)",
            "↩ Coup annulé • À ${player.name} de jouer ($rem)",
            "↩ Movimiento deshecho • Juega ${player.name} ($rem)",
            "↩ 已撤销一步 • 轮到 ${player.name}（$rem）"
        )
        return ActionResult.Success
    }

    fun passBlockedTurn(seatIndex: Int): ActionResult {
        if (seatIndex != currentTurnSeat) {
            return ActionResult.Invalid(
                trText(
                    "Wait for your turn!",
                    "Sıranızı bekleyin!",
                    "Warte auf deinen Zug!",
                    "Attendez votre tour !",
                    "¡Espera tu turno!",
                    "请等待你的回合！"
                )
            )
        }
        if (phase != TurnPhase.BLOCKED_NO_MOVES) {
            return ActionResult.Invalid(
                trText(
                    "You still have legal moves available!",
                    "Hâlâ oynayabileceğiniz geçerli hamleler var!",
                    "Du hast noch gültige Züge!",
                    "Vous avez encore des coups légaux disponibles !",
                    "¡Todavía tienes jugadas legales disponibles!",
                    "你还有合法的走棋步数！"
                )
            )
        }
        val player = seats[seatIndex]
        val rollText = currentDice?.let { "${it.die1}-${it.die2}" } ?: ""
        finishTurn(
            summaryPrefix = trText(
                "🚫 ${player.name} rolled $rollText (blocked).",
                "🚫 ${player.name} $rollText attı (gele / hamle yok).",
                "🚫 ${player.name} würfelte $rollText (blockiert).",
                "🚫 ${player.name} a lancé $rollText (bloqué).",
                "🚫 ${player.name} sacó $rollText (bloqueado).",
                "🚫 ${player.name} 掷出 $rollText（无路可走）。"
            )
        )
        return ActionResult.Success
    }

    private fun finishTurn(summaryPrefix: String) {
        lastCompletedTurnSteps = currentTurnSteps.toList()
        undoStack.clear()
        currentTurnSteps.clear()

        currentTurnSeat = (currentTurnSeat + 1).mod(2)
        phase = TurnPhase.WAITING_FOR_ROLL
        val nextPlayer = seats[currentTurnSeat]
        statusBanner = trText(
            "$summaryPrefix ${nextPlayer.name}'s turn to roll!",
            "$summaryPrefix Zar sırası: ${nextPlayer.name}!",
            "$summaryPrefix ${nextPlayer.name} ist mit Würfeln dran!",
            "$summaryPrefix À ${nextPlayer.name} de lancer !",
            "$summaryPrefix ¡Turno de tirar para ${nextPlayer.name}!",
            "$summaryPrefix 轮到 ${nextPlayer.name} 掷骰！"
        )
    }

    private fun concludeRound(winnerSeat: Int) {
        val winner = seats[winnerSeat]
        val loser = seats[(winnerSeat + 1).mod(2)]

        val loserOff = board.borneOffCount(loser.color)
        val loserBar = board.barCount(loser.color)
        val loserInWinnerHome = if (winner.color == CheckerColor.WHITE) {
            (1..6).any { board.friendlyCount(loser.color, it) > 0 }
        } else {
            (19..24).any { board.friendlyCount(loser.color, it) > 0 }
        }

        val winType = when {
            loserOff > 0 -> WinType.NORMAL
            loserBar > 0 || loserInWinnerHome -> WinType.KAPALI_MARS
            else -> WinType.MARS
        }

        winner.matchScore += winType.pointsAwarded
        val matchDone = winner.matchScore >= targetScore
        phase = if (matchDone) TurnPhase.MATCH_OVER else TurnPhase.ROUND_OVER
        lastCompletedTurnSteps = currentTurnSteps.toList()
        undoStack.clear()

        val whiteScore = seats[0].matchScore
        val blackScore = seats[1].matchScore

        roundSummary = RoundResultSummary(
            roundNumber = roundNumber,
            winnerSeat = winnerSeat,
            winnerName = winner.name,
            winType = winType,
            pointsEarned = winType.pointsAwarded,
            whiteScore = whiteScore,
            blackScore = blackScore,
            targetScore = targetScore,
            isMatchFinished = matchDone
        )

        val winLbl = winType.localizedLabel
        statusBanner = if (matchDone) {
            trText(
                "🏆 ${winner.name} wins the Tavla Match ($whiteScore–$blackScore) via $winLbl!",
                "🏆 ${winner.name} $winLbl ile Tavla maçını kazandı ($whiteScore–$blackScore)!",
                "🏆 ${winner.name} gewinnt das Tavla-Match ($whiteScore–$blackScore) durch $winLbl!",
                "🏆 ${winner.name} remporte la partie de Tavla ($whiteScore–$blackScore) par $winLbl !",
                "🏆 ¡${winner.name} gana la partida de Tavla ($whiteScore–$blackScore) con $winLbl!",
                "🏆 ${winner.name} 以 $winLbl 赢得双陆棋比赛（$whiteScore–$blackScore）！"
            )
        } else {
            trText(
                "🎉 ${winner.name} wins Round $roundNumber — $winLbl! Score: $whiteScore–$blackScore",
                "🎉 ${winner.name} El $roundNumber'i kazandı — $winLbl! Skor: $whiteScore–$blackScore",
                "🎉 ${winner.name} gewinnt Runde $roundNumber — $winLbl! Stand: $whiteScore–$blackScore",
                "🎉 ${winner.name} gagne la manche $roundNumber — $winLbl ! Score : $whiteScore–$blackScore",
                "🎉 ¡${winner.name} gana la ronda $roundNumber — $winLbl! Marcador: $whiteScore–$blackScore",
                "🎉 ${winner.name} 赢得第 $roundNumber 局 — $winLbl！比分：$whiteScore–$blackScore"
            )
        }
    }

    fun convertDisconnectedPlayerToBot(address: String): String? {
        val seat = seats.firstOrNull { it.clientAddress == address } ?: return null
        val oldName = seat.name
        seat.seatType = SeatType.BOT
        seat.isConnected = false
        seat.clientAddress = null
        val botSuffix = trText("Bot", "Bot", "Bot", "Bot", "Bot", "AI")
        seat.name = "$oldName ($botSuffix)"
        val colorLbl = seat.color.localizedLabel
        val note = trText(
            "✈️ $oldName disconnected — Smart Tavla Bot took over $colorLbl!",
            "✈️ $oldName bağlantısı kesildi — Akıllı Tavla Botu $colorLbl pulları devraldı!",
            "✈️ $oldName getrennt — Tavla-Bot hat $colorLbl übernommen!",
            "✈️ $oldName déconnecté — Le bot Tavla a repris les $colorLbl !",
            "✈️ $oldName se desconectó — ¡El bot de Tavla tomó el control de $colorLbl!",
            "✈️ $oldName 已断开连接——智能双陆棋 AI 已接管$colorLbl！"
        )
        statusBanner = note
        return note
    }

    /**
     * For testing custom mid-game / bear-off / Mars board states cleanly.
     */
    internal fun setBoardForTesting(customBoard: BoardSnapshot, turnSeat: Int = 0) {
        board = customBoard
        currentTurnSeat = turnSeat
        phase = TurnPhase.WAITING_FOR_ROLL
        currentDice = null
        undoStack.clear()
        currentTurnSteps.clear()
    }

    fun buildViewForSeat(viewerSeat: Int): PlayerGameView {
        val publicPlayers = seats.map { s ->
            PublicPlayerInfo(
                seatIndex = s.seatIndex,
                name = s.name,
                color = s.color,
                isBot = s.isBot,
                isConnected = s.isConnected,
                matchScore = s.matchScore,
                barCount = board.barCount(s.color),
                borneOffCount = board.borneOffCount(s.color),
                pipCount = board.pipCount(s.color),
                isCurrentTurn = !isRoundOrMatchOver && currentTurnSeat == s.seatIndex
            )
        }

        val effectiveViewer = if (isPassAndPlay) currentTurnSeat else viewerSeat
        val includeLegalSteps = (effectiveViewer == currentTurnSeat && phase == TurnPhase.MOVING)

        return PlayerGameView(
            mySeatIndex = viewerSeat,
            isPassAndPlay = isPassAndPlay,
            roundNumber = roundNumber,
            targetScore = targetScore,
            phase = phase,
            currentTurnSeat = currentTurnSeat,
            players = publicPlayers,
            points = board.points.toList(),
            whiteBar = board.whiteBar,
            blackBar = board.blackBar,
            whiteBorneOff = board.whiteBorneOff,
            blackBorneOff = board.blackBorneOff,
            diceRoll = currentDice,
            legalSteps = if (includeLegalSteps) getLegalSteps() else emptyList(),
            compoundMoves = if (includeLegalSteps) getCompoundMoveOptions() else emptyList(),
            canUndoTurnStep = includeLegalSteps && undoStack.isNotEmpty(),
            lastTurnSteps = lastCompletedTurnSteps,
            statusBanner = statusBanner,
            roundSummary = roundSummary
        )
    }
}

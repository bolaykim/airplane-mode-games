package com.okey.game.engine

import com.airplanemodegames.i18n.trText
import com.okey.game.model.LobbySeat
import com.okey.game.model.OkeyTile
import com.okey.game.model.OpponentSummary
import com.okey.game.model.PlayerGameView
import com.okey.game.model.RACK_SLOTS
import com.okey.game.model.RoundEndReason
import com.okey.game.model.RoundSummary
import com.okey.game.model.SeatType
import com.okey.game.model.TileColor
import com.okey.game.model.TurnPhase
import com.okey.game.model.WinType
import kotlin.random.Random

class OkeyEngine(private val random: Random = Random.Default) {

    var matchNumber: Int = 1
        private set
    var roundNumber: Int = 0
        private set
    var targetStartingScore: Int = 20
        private set
    var seats: List<LobbySeat> = emptyList()
        private set
    var scores: IntArray = IntArray(4) { 20 }
        private set

    var startingSeat: Int = 0
        private set
    var currentTurnSeat: Int = 0
        private set
    var phase: TurnPhase = TurnPhase.WAITING_DISCARD
        private set

    lateinit var indicatorTile: OkeyTile
        private set
    lateinit var okeyColor: TileColor
        private set
    var okeyNumber: Int = 1
        private set

    private val drawPile = mutableListOf<OkeyTile>()
    private val racks = Array(4) { MutableList<OkeyTile?>(RACK_SLOTS) { null } }
    private val discardPiles = Array(4) { mutableListOf<OkeyTile>() }

    private var turnCountInRound: Int = 0
    private var gostergeClaimedBySeat: Int? = null
    private var lastActionText: String = trText(
        "New round started.",
        "Yeni el başladı.",
        "Neue Runde gestartet.",
        "Nouvelle manche commencée.",
        "Nueva ronda iniciada.",
        "新一局开始。"
    )
    private var roundSummary: RoundSummary? = null

    companion object {
        fun createDeck106(): List<OkeyTile> {
            val deck = mutableListOf<OkeyTile>()
            var id = 0
            for (copy in 0 until 2) {
                for (color in TileColor.entries) {
                    for (num in 1..13) {
                        deck.add(OkeyTile(id = id++, color = color, number = num, isFakeJoker = false))
                    }
                }
            }
            // 2 Fake Jokers (Sahte Okey)
            deck.add(OkeyTile(id = id++, color = null, number = 0, isFakeJoker = true))
            deck.add(OkeyTile(id = id++, color = null, number = 0, isFakeJoker = true))
            return deck
        }
    }

    fun startNewMatch(
        lobbySeats: List<LobbySeat>,
        startingScore: Int,
        matchNumber: Int
    ) {
        require(lobbySeats.size == 4) { "Okey requires exactly 4 seats." }
        this.matchNumber = matchNumber
        this.roundNumber = 0
        this.targetStartingScore = startingScore
        this.seats = lobbySeats
        this.scores = IntArray(4) { startingScore }
        this.startingSeat = 0
        startNextRound()
    }

    fun startNextRound() {
        roundNumber++
        if (roundNumber > 1) {
            startingSeat = (startingSeat + 1) % 4
        }
        currentTurnSeat = startingSeat
        phase = TurnPhase.WAITING_DISCARD
        turnCountInRound = 0
        gostergeClaimedBySeat = null
        roundSummary = null

        val deck = createDeck106().shuffled(random).toMutableList()

        // Pick indicator (Gösterge) — must be a numbered tile, not a Fake Joker
        val indicatorIdx = deck.indexOfFirst { !it.isFakeJoker }
        indicatorTile = deck.removeAt(indicatorIdx)
        okeyColor = indicatorTile.color!!
        okeyNumber = if (indicatorTile.number == 13) 1 else indicatorTile.number + 1

        // Clear racks and discard piles
        for (s in 0 until 4) {
            racks[s] = MutableList(RACK_SLOTS) { null }
            discardPiles[s].clear()
        }

        // Deal 15 to startingSeat, 14 to the others
        for (s in 0 until 4) {
            val count = if (s == startingSeat) 15 else 14
            for (i in 0 until count) {
                racks[s][i] = deck.removeAt(0)
            }
            // Auto-sort initial hand neatly for better UX
            racks[s] = OkeyHandValidator.autoArrangeStandard(racks[s], okeyColor, okeyNumber).toMutableList()
        }

        drawPile.clear()
        drawPile.addAll(deck)

        val starterName = seats[startingSeat].name
        val indLabel = indicatorTile.shortLabel()
        lastActionText = trText(
            "Round $roundNumber started. Indicator: $indLabel. Turn: $starterName (15 tiles).",
            "El $roundNumber başladı. Gösterge: $indLabel. Sıra: $starterName (15 taş).",
            "Runde $roundNumber gestartet. Anzeiger: $indLabel. Am Zug: $starterName (15 Steine).",
            "Manche $roundNumber commencée. Indicateur : $indLabel. Tour : $starterName (15 tuiles).",
            "Ronda $roundNumber iniciada. Indicador: $indLabel. Turno: $starterName (15 fichas).",
            "第 $roundNumber 局开始。指示牌：$indLabel。轮到：$starterName（15张牌）。"
        )
    }

    fun updateSeatsMetadata(updatedSeats: List<LobbySeat>) {
        if (updatedSeats.size == 4) {
            seats = updatedSeats
        }
    }

    fun getRackTiles(seat: Int): List<OkeyTile> = racks[seat].filterNotNull()

    fun getLeftDiscardTop(seat: Int): OkeyTile? {
        val leftSeat = (seat + 3) % 4
        return discardPiles[leftSeat].lastOrNull()
    }

    fun getDrawPileCount(): Int = drawPile.size

    fun canClaimGosterge(seat: Int): Boolean {
        if (phase != TurnPhase.WAITING_DISCARD) return false
        if (currentTurnSeat != seat) return false
        if (turnCountInRound != 0) return false
        if (gostergeClaimedBySeat != null) return false
        return racks[seat].any {
            it != null && !it.isFakeJoker && it.color == indicatorTile.color && it.number == indicatorTile.number
        }
    }

    fun claimGosterge(seat: Int): Result<Unit> {
        if (!canClaimGosterge(seat)) {
            return Result.failure(
                IllegalStateException(
                    trText(
                        "Indicator cannot be claimed right now.",
                        "Gösterge şu an gösterilemez.",
                        "Anzeiger kann jetzt nicht gezeigt werden.",
                        "Impossible d'annoncer l'indicateur maintenant.",
                        "No se puede mostrar el indicador ahora.",
                        "当前无法亮出指示牌。"
                    )
                )
            )
        }
        gostergeClaimedBySeat = seat
        for (s in 0 until 4) {
            if (s != seat) {
                scores[s] = (scores[s] - 1).coerceAtLeast(0)
            }
        }
        val name = seats[seat].name
        lastActionText = trText(
            "$name claimed the Indicator! -1 pt to other players.",
            "$name Gösterge yaptı! Diğer oyunculardan -1 puan.",
            "$name hat den Anzeiger gezeigt! -1 Pkt. für alle anderen.",
            "$name a annoncé l'indicateur ! -1 pt aux autres joueurs.",
            "¡$name mostró el indicador! -1 pt para los demás jugadores.",
            "$name 亮出指示牌！其他玩家各扣 1 分。"
        )

        if (scores.any { it <= 0 }) {
            concludeMatchByScore(preferredWinner = seat)
        }
        return Result.success(Unit)
    }

    fun drawFromPile(seat: Int): Result<OkeyTile> {
        if (currentTurnSeat != seat || phase != TurnPhase.WAITING_DRAW) {
            return Result.failure(
                IllegalStateException(
                    trText(
                        "You cannot draw from the deck right now.",
                        "Şu an ortadan taş çekemezsin.",
                        "Du kannst jetzt keinen Stein vom Stapel ziehen.",
                        "Vous ne pouvez pas piocher maintenant.",
                        "No puedes robar del mazo ahora mismo.",
                        "当前无法从牌堆摸牌。"
                    )
                )
            )
        }
        if (drawPile.isEmpty()) {
            endRoundByEmptyPile()
            return Result.failure(
                IllegalStateException(
                    trText(
                        "No tiles left in the deck.",
                        "Ortada taş kalmadı.",
                        "Keine Steine mehr im Stapel.",
                        "Plus de tuiles dans la pioche.",
                        "No quedan fichas en el mazo.",
                        "牌堆已无牌。"
                    )
                )
            )
        }
        val drawn = drawPile.removeAt(0)
        placeTileInFirstEmptySlot(seat, drawn)
        phase = TurnPhase.WAITING_DISCARD
        val name = seats[seat].name
        lastActionText = trText(
            "$name drew from the deck.",
            "$name ortadan taş çekti.",
            "$name hat vom Stapel gezogen.",
            "$name a pioché au centre.",
            "$name robó del mazo.",
            "$name 从牌堆摸了一张牌。"
        )
        return Result.success(drawn)
    }

    fun drawFromLeftDiscard(seat: Int): Result<OkeyTile> {
        if (currentTurnSeat != seat || phase != TurnPhase.WAITING_DRAW) {
            return Result.failure(
                IllegalStateException(
                    trText(
                        "You cannot take the left discard right now.",
                        "Şu an yandan taş alamazsın.",
                        "Du kannst jetzt keinen abgelegten Stein nehmen.",
                        "Vous ne pouvez pas prendre la défausse de gauche maintenant.",
                        "No puedes tomar el descarte izquierdo ahora mismo.",
                        "当前无法拿取上家弃牌。"
                    )
                )
            )
        }
        val leftSeat = (seat + 3) % 4
        val pile = discardPiles[leftSeat]
        if (pile.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    trText(
                        "Left player hasn't discarded any tiles.",
                        "Sol oyuncunun attığı taş yok.",
                        "Der linke Spieler hat noch keinen Stein abgelegt.",
                        "Le joueur de gauche n'a défaussé aucune tuile.",
                        "El jugador de la izquierda no ha descartado fichas.",
                        "上家还没有打出弃牌。"
                    )
                )
            )
        }
        val drawn = pile.removeAt(pile.lastIndex)
        placeTileInFirstEmptySlot(seat, drawn)
        phase = TurnPhase.WAITING_DISCARD
        val name = seats[seat].name
        val tileLabel = drawn.shortLabel()
        lastActionText = trText(
            "$name took $tileLabel from the left.",
            "$name yandan $tileLabel aldı.",
            "$name hat $tileLabel von links genommen.",
            "$name a pris $tileLabel à gauche.",
            "$name tomó $tileLabel de la izquierda.",
            "$name 拿取了上家的 $tileLabel。"
        )
        return Result.success(drawn)
    }

    fun discardTile(seat: Int, tileId: Int): Result<Unit> {
        if (currentTurnSeat != seat || phase != TurnPhase.WAITING_DISCARD) {
            return Result.failure(
                IllegalStateException(
                    trText(
                        "You cannot discard a tile right now.",
                        "Şu an taş atamazsın.",
                        "Du kannst jetzt keinen Stein ablegen.",
                        "Vous ne pouvez pas défausser maintenant.",
                        "No puedes descartar una ficha ahora mismo.",
                        "当前无法出牌。"
                    )
                )
            )
        }
        val slotIdx = racks[seat].indexOfFirst { it?.id == tileId }
        if (slotIdx < 0) {
            return Result.failure(
                IllegalArgumentException(
                    trText(
                        "Tile not found on rack.",
                        "Taş ıstakada bulunamadı.",
                        "Stein nicht auf dem Brett gefunden.",
                        "Tuile introuvable sur le chevalet.",
                        "Ficha no encontrada en el atril.",
                        "在牌架上未找到该牌。"
                    )
                )
            )
        }
        val tile = racks[seat][slotIdx]!!
        racks[seat][slotIdx] = null
        discardPiles[seat].add(tile)
        turnCountInRound++

        if (drawPile.isEmpty()) {
            endRoundByEmptyPile()
            return Result.success(Unit)
        }

        currentTurnSeat = (seat + 1) % 4
        phase = TurnPhase.WAITING_DRAW
        val name = seats[seat].name
        val tileLabel = tile.shortLabel()
        val nextName = seats[currentTurnSeat].name
        lastActionText = trText(
            "$name discarded $tileLabel. Turn: $nextName.",
            "$name $tileLabel attı. Sıra: $nextName.",
            "$name hat $tileLabel abgelegt. Am Zug: $nextName.",
            "$name a défaussé $tileLabel. Tour : $nextName.",
            "$name descartó $tileLabel. Turno: $nextName.",
            "$name 打出了 $tileLabel。轮到：$nextName。"
        )
        return Result.success(Unit)
    }

    fun finishWithTile(seat: Int, tileId: Int): Result<WinType> {
        if (currentTurnSeat != seat || phase != TurnPhase.WAITING_DISCARD) {
            return Result.failure(
                IllegalStateException(
                    trText(
                        "You cannot finish right now.",
                        "Şu an bitemezsin.",
                        "Du kannst die Runde jetzt nicht beenden.",
                        "Vous ne pouvez pas finir maintenant.",
                        "No puedes cerrar la ronda ahora mismo.",
                        "当前无法胡牌。"
                    )
                )
            )
        }
        val slotIdx = racks[seat].indexOfFirst { it?.id == tileId }
        if (slotIdx < 0) {
            return Result.failure(
                IllegalArgumentException(
                    trText(
                        "Finishing tile not found on rack.",
                        "Atılacak taş ıstakada bulunamadı.",
                        "Schlussstein nicht auf dem Brett gefunden.",
                        "Tuile finale introuvable sur le chevalet.",
                        "Ficha final no encontrada en el atril.",
                        "在牌架上未找到要打出的收尾牌。"
                    )
                )
            )
        }
        val finishingTile = racks[seat][slotIdx]!!
        val remaining14 = racks[seat].filterIndexed { idx, t -> idx != slotIdx && t != null }.filterNotNull()
        val baseWin = OkeyHandValidator.validateWinningHand(remaining14, okeyColor, okeyNumber)
            ?: return Result.failure(
                IllegalStateException(
                    trText(
                        "Your remaining 14 tiles do not form a valid Okey hand!",
                        "Elindeki 14 taş geçerli bir Okey dizilimi oluşturmuyor!",
                        "Deine 14 Steine bilden keine gültige Okey-Hand!",
                        "Vos 14 tuiles ne forment pas une main d'Okey valide !",
                        "¡Tus 14 fichas no forman una mano válida de Okey!",
                        "手中的 14 张牌未组成有效的 Okey 牌型！"
                    )
                )
            )

        val finalWin = if (finishingTile.isRealOkey(okeyColor, okeyNumber)) {
            WinType.OKEY_DISCARD
        } else {
            baseWin
        }

        val deducted = if (finalWin == WinType.STANDARD) 2 else 4
        for (s in 0 until 4) {
            if (s != seat) {
                scores[s] = (scores[s] - deducted).coerceAtLeast(0)
            }
        }

        val isMatchOver = scores.any { it <= 0 }
        val matchWinner = if (isMatchOver) determineMatchWinner(preferredSeat = seat) else null

        phase = if (isMatchOver) TurnPhase.MATCH_OVER else TurnPhase.ROUND_OVER
        val name = seats[seat].name
        val winLbl = finalWin.localizedLabel
        lastActionText = trText(
            "$name finished the round with $winLbl!",
            "$name $winLbl ile eli bitirdi!",
            "$name hat die Runde mit $winLbl beendet!",
            "$name a remporté la manche avec $winLbl !",
            "¡$name cerró la ronda con $winLbl!",
            "$name 以 $winLbl 赢得本局！"
        )
        roundSummary = RoundSummary(
            roundNumber = roundNumber,
            endReason = RoundEndReason.PLAYER_WON,
            winnerSeat = seat,
            winnerName = seats[seat].name,
            winType = finalWin,
            pointsDeducted = deducted,
            scoresBySeat = scores.toList(),
            winningHand = remaining14,
            finishingTile = finishingTile,
            isMatchOver = isMatchOver,
            matchWinnerSeat = matchWinner,
            matchWinnerName = matchWinner?.let { seats[it].name }
        )
        return Result.success(finalWin)
    }

    fun moveRackTile(seat: Int, fromSlot: Int, toSlot: Int): Result<Unit> {
        if (fromSlot !in 0 until RACK_SLOTS || toSlot !in 0 until RACK_SLOTS) {
            return Result.failure(
                IllegalArgumentException(
                    trText(
                        "Invalid rack slot.",
                        "Geçersiz ıstaka konumu.",
                        "Ungültiger Platz auf dem Brett.",
                        "Emplacement de chevalet invalide.",
                        "Posición de atril no válida.",
                        "无效的牌架位置。"
                    )
                )
            )
        }
        if (fromSlot == toSlot) return Result.success(Unit)
        val tmp = racks[seat][fromSlot]
        racks[seat][fromSlot] = racks[seat][toSlot]
        racks[seat][toSlot] = tmp
        return Result.success(Unit)
    }

    fun autoArrange(seat: Int, pairsMode: Boolean) {
        racks[seat] = if (pairsMode) {
            OkeyHandValidator.autoArrangePairs(racks[seat], okeyColor, okeyNumber).toMutableList()
        } else {
            OkeyHandValidator.autoArrangeStandard(racks[seat], okeyColor, okeyNumber).toMutableList()
        }
    }

    private fun placeTileInFirstEmptySlot(seat: Int, tile: OkeyTile) {
        val emptyIdx = racks[seat].indexOfFirst { it == null }
        if (emptyIdx >= 0) {
            racks[seat][emptyIdx] = tile
        }
    }

    private fun endRoundByEmptyPile() {
        phase = TurnPhase.ROUND_OVER
        lastActionText = trText(
            "Deck is empty — Round is a draw!",
            "Ortadaki taşlar bitti — El berabere!",
            "Stapel ist leer — Unentschieden!",
            "La pioche est vide — Manche nulle !",
            "Se acabó el mazo — ¡Ronda empatada!",
            "牌堆已摸完——本局平局！"
        )
        roundSummary = RoundSummary(
            roundNumber = roundNumber,
            endReason = RoundEndReason.DRAW_PILE_EMPTY,
            scoresBySeat = scores.toList(),
            isMatchOver = false
        )
    }

    private fun concludeMatchByScore(preferredWinner: Int) {
        val matchWinner = determineMatchWinner(preferredWinner)
        phase = TurnPhase.MATCH_OVER
        roundSummary = RoundSummary(
            roundNumber = roundNumber,
            endReason = RoundEndReason.PLAYER_WON,
            winnerSeat = preferredWinner,
            winnerName = seats[preferredWinner].name,
            pointsDeducted = 1,
            scoresBySeat = scores.toList(),
            isMatchOver = true,
            matchWinnerSeat = matchWinner,
            matchWinnerName = seats[matchWinner].name
        )
    }

    private fun determineMatchWinner(preferredSeat: Int): Int {
        val maxScore = scores.maxOrNull() ?: return preferredSeat
        if (scores[preferredSeat] == maxScore) return preferredSeat
        return scores.indexOfFirst { it == maxScore }.takeIf { it >= 0 } ?: preferredSeat
    }

    fun projectViewForSeat(seat: Int, isPassAndPlay: Boolean = false): PlayerGameView {
        val opponentOrder = listOf((seat + 1) % 4, (seat + 2) % 4, (seat + 3) % 4)
        val opponents = opponentOrder.map { oppSeat ->
            val info = seats[oppSeat]
            OpponentSummary(
                seatIndex = oppSeat,
                name = info.name,
                type = info.type,
                isConnected = info.isConnected,
                score = scores[oppSeat],
                tileCount = racks[oppSeat].count { it != null },
                discardPile = discardPiles[oppSeat].toList(),
                isCurrentTurn = (currentTurnSeat == oppSeat && (phase == TurnPhase.WAITING_DRAW || phase == TurnPhase.WAITING_DISCARD))
            )
        }
        return PlayerGameView(
            matchNumber = matchNumber,
            roundNumber = roundNumber,
            targetStartingScore = targetStartingScore,
            viewerSeat = seat,
            currentTurnSeat = currentTurnSeat,
            phase = phase,
            indicatorTile = indicatorTile,
            okeyColor = okeyColor,
            okeyNumber = okeyNumber,
            drawPileCount = drawPile.size,
            myRack = racks[seat].toList(),
            myDiscardPile = discardPiles[seat].toList(),
            myScore = scores[seat],
            canClaimGosterge = canClaimGosterge(seat),
            gostergeClaimedBySeat = gostergeClaimedBySeat,
            opponents = opponents,
            lastActionText = lastActionText,
            roundSummary = roundSummary,
            isPassAndPlay = isPassAndPlay
        )
    }
}

package com.dirtyseven.game.engine

import com.airplanemodegames.i18n.trText
import com.dirtyseven.game.model.Card
import com.dirtyseven.game.model.LobbySeat
import com.dirtyseven.game.model.PlayDirection
import com.dirtyseven.game.model.PlayerGameView
import com.dirtyseven.game.model.PlayerStanding
import com.dirtyseven.game.model.PublicPlayerInfo
import com.dirtyseven.game.model.Rank
import com.dirtyseven.game.model.SeatType
import com.dirtyseven.game.model.Suit
import kotlin.random.Random

/**
 * Authoritative Turkish Pis Yedili ("Dirty Seven") 4-player game engine.
 *
 * Rules implemented:
 * - 4 seats total (humans + AI bots filling remaining seats).
 * - 7 cards dealt to each player; 1 non-special card flipped to start discard pile.
 * - 7: +3 draw penalty (stackable with another 7 of any suit -> +6, +9, +12).
 * - J (Vale): Wild card (playable when no active 7 penalty), chooses new activeSuit.
 * - 10: Reverses play direction (Clockwise <-> Counter-Clockwise).
 * - A (As): Skips the next player's turn.
 * - Drawing: When pendingDrawCount == 0, draw 1 card; if playable, player may play it
 *   immediately or pass; otherwise turn advances automatically.
 * - "TEK!" rule: When playing from 2 cards down to 1 card, player must have armed TEK!
 *   Forgetting to call TEK! incurs an immediate +2 card penalty.
 * - Quick Match Win: First player to empty their hand (0 cards) wins immediately.
 */
class PisYediliEngine(
    private val random: Random = Random.Default
) {
    data class SeatState(
        val seatIndex: Int,
        var name: String,
        var seatType: SeatType,
        var clientAddress: String? = null,
        var isConnected: Boolean = true,
        val hand: MutableList<Card> = mutableListOf(),
        var tekArmed: Boolean = false,
        var declaredTek: Boolean = false
    ) {
        val isBot: Boolean get() = seatType == SeatType.BOT
    }

    sealed interface MoveResult {
        data class Success(val summary: String, val gameEnded: Boolean) : MoveResult
        data class Invalid(val reason: String) : MoveResult
    }

    private val seats: MutableList<SeatState> = mutableListOf()
    private val drawPile: MutableList<Card> = mutableListOf()
    private val discardPile: MutableList<Card> = mutableListOf()

    var activeSuit: Suit = Suit.CLUBS
        private set
    var currentTurnSeat: Int = 0
        private set
    var direction: PlayDirection = PlayDirection.CLOCKWISE
        private set
    var pendingDrawCount: Int = 0
        private set
    var hasDrawnThisTurn: Boolean = false
        private set
    var lastDrawnCardId: Int? = null
        private set
    var statusBanner: String = ""
        private set
    var winnerSeatIndex: Int? = null
        private set

    private val eventLog: ArrayDeque<String> = ArrayDeque()

    val isGameOver: Boolean
        get() = winnerSeatIndex != null

    val topDiscard: Card
        get() = discardPile.last()

    val drawPileCount: Int
        get() = drawPile.size

    fun getSeats(): List<SeatState> = seats

    fun startNewMatch(
        lobbySeats: List<LobbySeat>,
        startingSeat: Int = 0,
        customDeckOrder: List<Card>? = null
    ) {
        require(lobbySeats.size == 4) { "Pis Yedili requires exactly 4 seats (humans + bots)." }

        seats.clear()
        lobbySeats.sortedBy { it.seatIndex }.forEach { lobby ->
            seats.add(
                SeatState(
                    seatIndex = lobby.seatIndex,
                    name = lobby.name,
                    seatType = lobby.seatType,
                    clientAddress = lobby.clientAddress,
                    isConnected = lobby.isConnected
                )
            )
        }

        drawPile.clear()
        discardPile.clear()
        eventLog.clear()

        val deck = customDeckOrder?.toMutableList() ?: Card.fullDeck().shuffled(random).toMutableList()

        // Deal 7 cards to each of the 4 players
        repeat(7) {
            for (seat in seats) {
                seat.hand.add(deck.removeAt(0))
            }
        }
        seats.forEach { sortHand(it.hand) }

        // Pick a clean non-special starter card so turn 1 starts fairly
        val starterIdx = deck.indexOfFirst { !it.rank.isSpecial }.takeIf { it >= 0 } ?: 0
        val starterCard = deck.removeAt(starterIdx)
        discardPile.add(starterCard)
        drawPile.addAll(deck)

        activeSuit = starterCard.suit
        currentTurnSeat = startingSeat.mod(4)
        direction = PlayDirection.CLOCKWISE
        pendingDrawCount = 0
        hasDrawnThisTurn = false
        lastDrawnCardId = null
        winnerSeatIndex = null

        val opener = seats[currentTurnSeat].name
        statusBanner = trText(
            "Match started! Top card ${starterCard.shortLabel} — $opener's turn",
            "Maç başladı! Üst kart ${starterCard.shortLabel} — Sıra: $opener",
            "Spiel gestartet! Oberste Karte ${starterCard.shortLabel} — $opener ist am Zug",
            "Partie lancée ! Carte ${starterCard.shortLabel} — Tour de $opener",
            "¡Partida iniciada! Carta ${starterCard.shortLabel} — Turno de $opener",
            "对局开始！起始牌 ${starterCard.shortLabel} — 轮到 $opener"
        )
        pushEvent(
            trText(
                "Cards dealt! Starter card is ${starterCard.shortLabel}.",
                "Kartlar dağıtıldı! Başlangıç kartı ${starterCard.shortLabel}.",
                "Karten verteilt! Startkarte ist ${starterCard.shortLabel}.",
                "Cartes distribuées ! Carte de départ : ${starterCard.shortLabel}.",
                "¡Cartas repartidas! La carta inicial es ${starterCard.shortLabel}.",
                "发牌完成！起始牌为 ${starterCard.shortLabel}。"
            )
        )
    }

    /**
     * Checks whether [card] is legal for [seatIndex] to play right now.
     */
    fun canPlayCard(seatIndex: Int, card: Card): Boolean {
        if (isGameOver || seatIndex != currentTurnSeat) return false
        val seat = seats.getOrNull(seatIndex) ?: return false
        if (seat.hand.none { it.id == card.id }) return false

        // If player already drew 1 card this turn, they may play any playable card in hand
        // (Standard Pis Yedili allows playing the drawn card if legal; we restrict to the drawn card
        // so you can't draw just to stall and then play an old card).
        if (hasDrawnThisTurn && lastDrawnCardId != null && card.id != lastDrawnCardId) {
            return false
        }

        // Active Dirty Seven (+3/+6/+9/+12) stack: ONLY another 7 can be played!
        if (pendingDrawCount > 0) {
            return card.rank == Rank.SEVEN
        }

        // Normal state: Jack is wild, otherwise match activeSuit or topDiscard.rank
        if (card.rank == Rank.JACK) return true
        return card.suit == activeSuit || card.rank == topDiscard.rank
    }

    fun getPlayableCards(seatIndex: Int): List<Card> {
        val seat = seats.getOrNull(seatIndex) ?: return emptyList()
        return seat.hand.filter { canPlayCard(seatIndex, it) }
    }

    /**
     * Toggle "TEK!" declaration before playing from 2 cards down to 1 card.
     */
    fun setTekArmed(seatIndex: Int, armed: Boolean): MoveResult {
        if (isGameOver) return MoveResult.Invalid(matchAlreadyOverText())
        val seat = seats.getOrNull(seatIndex) ?: return MoveResult.Invalid(
            trText(
                "Invalid seat.",
                "Geçersiz koltuk.",
                "Ungültiger Platz.",
                "Siège invalide.",
                "Asiento no válido.",
                "无效座位。"
            )
        )
        if (seat.hand.size != 2) {
            return MoveResult.Invalid(
                trText(
                    "TEK! can only be armed when holding 2 cards.",
                    "TEK! yalnızca elinizde 2 kart varken açılabilir.",
                    "TEK! kann nur mit genau 2 Karten aktiviert werden.",
                    "TEK ! ne peut être activé qu'avec 2 cartes en main.",
                    "¡TEK! solo se puede activar al tener 2 cartas.",
                    "只有手剩 2 张牌时才能报单 TEK！"
                )
            )
        }
        seat.tekArmed = armed
        return MoveResult.Success(
            summary = if (armed) {
                trText(
                    "${seat.name} armed TEK!",
                    "${seat.name} TEK! hazırladı!",
                    "${seat.name} hat TEK! aktiviert!",
                    "${seat.name} a activé TEK !",
                    "¡${seat.name} activó TEK!",
                    "${seat.name} 已报单 TEK！"
                )
            } else {
                trText(
                    "${seat.name} unarmed TEK.",
                    "${seat.name} TEK iptal etti.",
                    "${seat.name} hat TEK deaktiviert.",
                    "${seat.name} a désactivé TEK.",
                    "${seat.name} desactivó TEK.",
                    "${seat.name} 取消了 TEK 报单。"
                )
            },
            gameEnded = false
        )
    }

    /**
     * Plays a card from [seatIndex]'s hand. If playing a Jack, [chosenSuit] sets [activeSuit].
     */
    fun playCard(
        seatIndex: Int,
        cardId: Int,
        chosenSuit: Suit? = null,
        callTekInline: Boolean = false
    ): MoveResult {
        if (isGameOver) return MoveResult.Invalid(matchAlreadyOverText())
        if (seatIndex != currentTurnSeat) return MoveResult.Invalid(notYourTurnText())

        val seat = seats[seatIndex]
        val cardIndex = seat.hand.indexOfFirst { it.id == cardId }
        if (cardIndex < 0) {
            return MoveResult.Invalid(
                trText(
                    "Card not found in hand.",
                    "Kart elde bulunamadı.",
                    "Karte nicht auf der Hand gefunden.",
                    "Carte introuvable dans la main.",
                    "Carta no encontrada en la mano.",
                    "手牌中未找到该牌。"
                )
            )
        }
        val card = seat.hand[cardIndex]

        if (!canPlayCard(seatIndex, card)) {
            return if (pendingDrawCount > 0) {
                MoveResult.Invalid(
                    trText(
                        "Must play a 7 to stack or draw $pendingDrawCount cards!",
                        "Cezayı katlamak için 7 atmalı veya $pendingDrawCount kart çekmelisiniz!",
                        "Spiele eine 7 zum Stapeln oder ziehe $pendingDrawCount Karten!",
                        "Jouez un 7 pour empiler ou piochez $pendingDrawCount cartes !",
                        "¡Debes jugar un 7 para apilar o robar $pendingDrawCount cartas!",
                        "必须打出 7 叠加，否则罚摸 $pendingDrawCount 张牌！"
                    )
                )
            } else {
                MoveResult.Invalid(
                    trText(
                        "${card.shortLabel} doesn't match ${activeSuit.symbol} or ${topDiscard.rank.label}.",
                        "${card.shortLabel}, ${activeSuit.symbol} veya ${topDiscard.rank.label} ile eşleşmiyor.",
                        "${card.shortLabel} passt nicht zu ${activeSuit.symbol} oder ${topDiscard.rank.label}.",
                        "${card.shortLabel} ne correspond pas à ${activeSuit.symbol} ni à ${topDiscard.rank.label}.",
                        "${card.shortLabel} no coincide con ${activeSuit.symbol} ni ${topDiscard.rank.label}.",
                        "${card.shortLabel} 与 ${activeSuit.symbol} 或 ${topDiscard.rank.label} 不匹配。"
                    )
                )
            }
        }

        val wasTwoCards = seat.hand.size == 2
        val saidTek = seat.tekArmed || callTekInline

        // Move card from hand to discard pile
        seat.hand.removeAt(cardIndex)
        discardPile.add(card)
        seat.tekArmed = false
        seat.declaredTek = false
        hasDrawnThisTurn = false
        lastDrawnCardId = null

        // Check immediate win (0 cards left)
        if (seat.hand.isEmpty()) {
            if (card.rank == Rank.JACK && chosenSuit != null) {
                activeSuit = chosenSuit
            } else {
                activeSuit = card.suit
            }
            winnerSeatIndex = seatIndex
            val winMsg = trText(
                "🏆 ${seat.name} played ${card.shortLabel} and won the match!",
                "🏆 ${seat.name} ${card.shortLabel} oynadı ve maçı kazandı!",
                "🏆 ${seat.name} spielte ${card.shortLabel} und hat gewonnen!",
                "🏆 ${seat.name} a joué ${card.shortLabel} et remporte la partie !",
                "🏆 ¡${seat.name} jugó ${card.shortLabel} y ganó la partida!",
                "🏆 ${seat.name} 打出 ${card.shortLabel} 赢得了比赛！"
            )
            statusBanner = winMsg
            pushEvent(winMsg)
            return MoveResult.Success(winMsg, gameEnded = true)
        }

        // Check TEK! rule when dropping from 2 cards -> 1 card
        var tekNote = ""
        if (wasTwoCards && seat.hand.size == 1) {
            if (saidTek) {
                seat.declaredTek = true
                tekNote = " — TEK!"
                pushEvent(
                    trText(
                        "🔥 ${seat.name} called TEK! (1 card left)",
                        "🔥 ${seat.name} TEK! dedi! (1 kart kaldı)",
                        "🔥 ${seat.name} rief TEK! (1 Karte übrig)",
                        "🔥 ${seat.name} a annoncé TEK ! (1 carte restante)",
                        "🔥 ¡${seat.name} cantó TEK! (queda 1 carta)",
                        "🔥 ${seat.name} 报单 TEK！（剩 1 张牌）"
                    )
                )
            } else {
                val drawn = drawCardsIntoHand(seat, 2)
                sortHand(seat.hand)
                tekNote = trText(
                    " — Forgot TEK! (+${drawn.size} penalty)",
                    " — TEK unutuldu! (+${drawn.size} ceza)",
                    " — TEK vergessen! (+${drawn.size} Strafe)",
                    " — Oubli de TEK ! (+${drawn.size} pénalité)",
                    " — ¡Olvidó TEK! (+${drawn.size} penalización)",
                    " — 忘记报单！（+${drawn.size} 罚牌）"
                )
                pushEvent(
                    trText(
                        "⚠️ ${seat.name} forgot to call TEK! Drew ${drawn.size} penalty cards.",
                        "⚠️ ${seat.name} TEK! demeyi unuttu! ${drawn.size} ceza kartı çekti.",
                        "⚠️ ${seat.name} hat TEK! vergessen! ${drawn.size} Strafkarten gezogen.",
                        "⚠️ ${seat.name} a oublié TEK ! ${drawn.size} cartes de pénalité piochées.",
                        "⚠️ ¡${seat.name} olvidó decir TEK! Robó ${drawn.size} cartas de penalización.",
                        "⚠️ ${seat.name} 忘记报单 TEK！罚摸 ${drawn.size} 张牌。"
                    )
                )
            }
        }

        // Apply card special effect & advance turn
        val actionSummary: String
        when (card.rank) {
            Rank.SEVEN -> {
                activeSuit = card.suit
                pendingDrawCount += 3
                advanceTurn(steps = 1)
                val target = seats[currentTurnSeat].name
                actionSummary = trText(
                    "${seat.name} played ${card.shortLabel}$tekNote! +$pendingDrawCount on $target",
                    "${seat.name} ${card.shortLabel} oynadı$tekNote! $target için +$pendingDrawCount",
                    "${seat.name} spielte ${card.shortLabel}$tekNote! +$pendingDrawCount für $target",
                    "${seat.name} a joué ${card.shortLabel}$tekNote ! +$pendingDrawCount pour $target",
                    "¡${seat.name} jugó ${card.shortLabel}$tekNote! +$pendingDrawCount para $target",
                    "${seat.name} 打出 ${card.shortLabel}$tekNote！$target 面临 +$pendingDrawCount"
                )
            }

            Rank.JACK -> {
                val targetSuit = chosenSuit ?: mostCommonSuitInHand(seat.hand)
                activeSuit = targetSuit
                advanceTurn(steps = 1)
                actionSummary = trText(
                    "${seat.name} played ${card.shortLabel}$tekNote → Suit is now ${targetSuit.symbol} ${targetSuit.localizedName}",
                    "${seat.name} ${card.shortLabel} oynadı$tekNote → Yeni renk: ${targetSuit.symbol} ${targetSuit.localizedName}",
                    "${seat.name} spielte ${card.shortLabel}$tekNote → Farbe ist jetzt ${targetSuit.symbol} ${targetSuit.localizedName}",
                    "${seat.name} a joué ${card.shortLabel}$tekNote → Couleur : ${targetSuit.symbol} ${targetSuit.localizedName}",
                    "${seat.name} jugó ${card.shortLabel}$tekNote → Palo actual: ${targetSuit.symbol} ${targetSuit.localizedName}",
                    "${seat.name} 打出 ${card.shortLabel}$tekNote → 花色变为 ${targetSuit.symbol} ${targetSuit.localizedName}"
                )
            }

            Rank.TEN -> {
                activeSuit = card.suit
                direction = direction.reversed()
                advanceTurn(steps = 1)
                val dirArrow = if (direction == PlayDirection.CLOCKWISE) {
                    trText("↻ Clockwise", "↻ Saat Yönü", "↻ Im Uhrzeigersinn", "↻ Sens horaire", "↻ Sentido horario", "↻ 顺时针")
                } else {
                    trText("↺ Counter-Clockwise", "↺ Ters Yön", "↺ Gegen Uhrzeigersinn", "↺ Sens inverse", "↺ Sentido antihorario", "↺ 逆时针")
                }
                actionSummary = trText(
                    "${seat.name} played ${card.shortLabel}$tekNote → Reversed ($dirArrow)!",
                    "${seat.name} ${card.shortLabel} oynadı$tekNote → Yön değişti ($dirArrow)!",
                    "${seat.name} spielte ${card.shortLabel}$tekNote → Richtung gewechselt ($dirArrow)!",
                    "${seat.name} a joué ${card.shortLabel}$tekNote → Sens inversé ($dirArrow) !",
                    "¡${seat.name} jugó ${card.shortLabel}$tekNote → Sentido invertido ($dirArrow)!",
                    "${seat.name} 打出 ${card.shortLabel}$tekNote → 方向反转（$dirArrow）！"
                )
            }

            Rank.ACE -> {
                activeSuit = card.suit
                val skippedSeat = nextSeatIndex(steps = 1)
                val skippedName = seats[skippedSeat].name
                advanceTurn(steps = 2)
                actionSummary = trText(
                    "${seat.name} played ${card.shortLabel}$tekNote → Skipped $skippedName!",
                    "${seat.name} ${card.shortLabel} oynadı$tekNote → $skippedName atlandı!",
                    "${seat.name} spielte ${card.shortLabel}$tekNote → $skippedName übersprungen!",
                    "${seat.name} a joué ${card.shortLabel}$tekNote → $skippedName passé !",
                    "¡${seat.name} jugó ${card.shortLabel}$tekNote → Saltó a $skippedName!",
                    "${seat.name} 打出 ${card.shortLabel}$tekNote → 跳过了 $skippedName！"
                )
            }

            else -> {
                activeSuit = card.suit
                advanceTurn(steps = 1)
                actionSummary = trText(
                    "${seat.name} played ${card.shortLabel}$tekNote",
                    "${seat.name} ${card.shortLabel} oynadı$tekNote",
                    "${seat.name} spielte ${card.shortLabel}$tekNote",
                    "${seat.name} a joué ${card.shortLabel}$tekNote",
                    "${seat.name} jugó ${card.shortLabel}$tekNote",
                    "${seat.name} 打出 ${card.shortLabel}$tekNote"
                )
            }
        }

        statusBanner = actionSummary
        pushEvent(actionSummary)
        return MoveResult.Success(actionSummary, gameEnded = false)
    }

    /**
     * Draws either the active 7-penalty stack (ending turn) or 1 normal card from the deck.
     */
    fun drawOrTakePenalty(seatIndex: Int): MoveResult {
        if (isGameOver) return MoveResult.Invalid(matchAlreadyOverText())
        if (seatIndex != currentTurnSeat) return MoveResult.Invalid(notYourTurnText())
        if (hasDrawnThisTurn) {
            return MoveResult.Invalid(
                trText(
                    "Already drew a card this turn — play it or pass.",
                    "Bu tur zaten kart çektiniz — oynayın veya pas geçin.",
                    "Bereits gezogen — spiele die Karte oder passe.",
                    "Carte déjà piochée ce tour — jouez-la ou passez.",
                    "Ya robaste una carta este turno: juégala o pasa.",
                    "本回合已摸过牌 — 请出牌或过牌。"
                )
            )
        }

        val seat = seats[seatIndex]
        seat.tekArmed = false

        // Case 1: Taking an active Dirty Seven penalty (+3, +6, +9, ...)
        if (pendingDrawCount > 0) {
            val countToDraw = pendingDrawCount
            pendingDrawCount = 0
            val drawn = drawCardsIntoHand(seat, countToDraw)
            seat.declaredTek = seat.hand.size == 1
            sortHand(seat.hand)
            advanceTurn(steps = 1)
            val nextPlayer = seats[currentTurnSeat].name
            val msg = trText(
                "${seat.name} drew ${drawn.size} penalty cards! $nextPlayer's turn",
                "${seat.name} ${drawn.size} ceza kartı çekti! Sıra: $nextPlayer",
                "${seat.name} zog ${drawn.size} Strafkarten! $nextPlayer ist am Zug",
                "${seat.name} a pioché ${drawn.size} cartes de pénalité ! Tour de $nextPlayer",
                "¡${seat.name} robó ${drawn.size} cartas de penalización! Turno de $nextPlayer",
                "${seat.name} 罚摸了 ${drawn.size} 张牌！轮到 $nextPlayer"
            )
            statusBanner = msg
            pushEvent(
                trText(
                    "${seat.name} took +${drawn.size} penalty cards.",
                    "${seat.name} +${drawn.size} ceza kartı aldı.",
                    "${seat.name} nahm +${drawn.size} Strafkarten.",
                    "${seat.name} a pris +${drawn.size} cartes de pénalité.",
                    "${seat.name} tomó +${drawn.size} cartas de penalización.",
                    "${seat.name} 接受了 +${drawn.size} 张罚牌。"
                )
            )
            return MoveResult.Success(msg, gameEnded = false)
        }

        // Case 2: Normal 1-card draw
        val drawn = drawCardsIntoHand(seat, 1)
        if (drawn.isEmpty()) {
            advanceTurn(steps = 1)
            val msg = trText(
                "No cards left to draw — ${seat.name} passed.",
                "Çekilecek kart kalmadı — ${seat.name} pas geçti.",
                "Keine Karten mehr im Stapel — ${seat.name} passt.",
                "Plus de cartes à piocher — ${seat.name} passe.",
                "No quedan cartas para robar — ${seat.name} pasó.",
                "牌堆已无牌可摸 — ${seat.name} 过牌。"
            )
            statusBanner = msg
            pushEvent(msg)
            return MoveResult.Success(msg, gameEnded = false)
        }

        val drawnCard = drawn.first()
        seat.declaredTek = false
        sortHand(seat.hand)

        hasDrawnThisTurn = true
        lastDrawnCardId = drawnCard.id

        // Check if the newly drawn card can be played right away
        return if (canPlayCard(seatIndex, drawnCard)) {
            val msg = trText(
                "${seat.name} drew a playable card",
                "${seat.name} oynanabilir bir kart çekti",
                "${seat.name} hat eine spielbare Karte gezogen",
                "${seat.name} a pioché une carte jouable",
                "${seat.name} robó una carta jugable",
                "${seat.name} 摸到了一张可出的牌"
            )
            statusBanner = msg
            pushEvent(
                trText(
                    "${seat.name} drew 1 card.",
                    "${seat.name} 1 kart çekti.",
                    "${seat.name} zog 1 Karte.",
                    "${seat.name} a pioché 1 carte.",
                    "${seat.name} robó 1 carta.",
                    "${seat.name} 摸了 1 张牌。"
                )
            )
            MoveResult.Success(msg, gameEnded = false)
        } else {
            hasDrawnThisTurn = false
            lastDrawnCardId = null
            advanceTurn(steps = 1)
            val nextPlayer = seats[currentTurnSeat].name
            val msg = trText(
                "${seat.name} drew 1 card → $nextPlayer's turn",
                "${seat.name} 1 kart çekti → Sıra: $nextPlayer",
                "${seat.name} zog 1 Karte → $nextPlayer ist am Zug",
                "${seat.name} a pioché 1 carte → Tour de $nextPlayer",
                "${seat.name} robó 1 carta → Turno de $nextPlayer",
                "${seat.name} 摸了 1 张牌 → 轮到 $nextPlayer"
            )
            statusBanner = msg
            pushEvent(
                trText(
                    "${seat.name} drew 1 card and passed.",
                    "${seat.name} 1 kart çekti ve pas geçti.",
                    "${seat.name} zog 1 Karte und passte.",
                    "${seat.name} a pioché 1 carte et passé.",
                    "${seat.name} robó 1 carta y pasó.",
                    "${seat.name} 摸了 1 张牌并过牌。"
                )
            )
            MoveResult.Success(msg, gameEnded = false)
        }
    }

    /**
     * Passes turn after drawing 1 playable card that the player chooses to keep.
     */
    fun passTurnAfterDraw(seatIndex: Int): MoveResult {
        if (isGameOver) return MoveResult.Invalid(matchAlreadyOverText())
        if (seatIndex != currentTurnSeat) return MoveResult.Invalid(notYourTurnText())
        if (!hasDrawnThisTurn) {
            return MoveResult.Invalid(
                trText(
                    "You must draw a card before passing.",
                    "Pas geçmeden önce kart çekmelisiniz.",
                    "Du musst vor dem Passen eine Karte ziehen.",
                    "Vous devez piocher une carte avant de passer.",
                    "Debes robar una carta antes de pasar.",
                    "过牌前必须先摸一张牌。"
                )
            )
        }

        val seat = seats[seatIndex]
        hasDrawnThisTurn = false
        lastDrawnCardId = null
        seat.tekArmed = false
        advanceTurn(steps = 1)
        val nextPlayer = seats[currentTurnSeat].name
        val msg = trText(
            "${seat.name} kept drawn card → $nextPlayer's turn",
            "${seat.name} çektiği kartı tuttu → Sıra: $nextPlayer",
            "${seat.name} behielt die Karte → $nextPlayer ist am Zug",
            "${seat.name} garde la carte → Tour de $nextPlayer",
            "${seat.name} guardó la carta → Turno de $nextPlayer",
            "${seat.name} 保留摸到的牌 → 轮到 $nextPlayer"
        )
        statusBanner = msg
        pushEvent(
            trText(
                "${seat.name} passed after drawing.",
                "${seat.name} kart çektikten sonra pas geçti.",
                "${seat.name} passte nach dem Ziehen.",
                "${seat.name} a passé après avoir pioché.",
                "${seat.name} pasó tras robar.",
                "${seat.name} 摸牌后过牌。"
            )
        )
        return MoveResult.Success(msg, gameEnded = false)
    }

    /**
     * Seamless mid-flight disconnect handler: converts a disconnected Bluetooth seat to an AI Bot
     * so remaining passengers can finish the round uninterrupted.
     */
    fun convertDisconnectedPlayerToBot(clientAddress: String): String? {
        val seat = seats.firstOrNull { it.clientAddress == clientAddress && it.seatType == SeatType.BLUETOOTH_HUMAN }
            ?: return null
        val oldName = seat.name
        seat.seatType = SeatType.BOT
        seat.isConnected = false
        val botSuffix = trText("Bot", "Bot", "Bot", "Bot", "Bot", "AI")
        seat.name = "$oldName ($botSuffix)"
        val note = trText(
            "✈️ $oldName disconnected — AI Bot took over Seat ${seat.seatIndex + 1}.",
            "✈️ $oldName bağlantısı koptu — Koltuk ${seat.seatIndex + 1} YZ Bot'a devredildi.",
            "✈️ $oldName getrennt — KI-Bot übernimmt Platz ${seat.seatIndex + 1}.",
            "✈️ $oldName déconnecté — un Bot IA reprend le Siège ${seat.seatIndex + 1}.",
            "✈️ $oldName se desconectó — Bot IA tomó el Asiento ${seat.seatIndex + 1}.",
            "✈️ $oldName 已断开连接 — AI 接管了座位 ${seat.seatIndex + 1}。"
        )
        statusBanner = note
        pushEvent(note)
        return note
    }

    /**
     * Builds a sanitized snapshot for [viewerSeat] (hiding opponents' hole cards).
     */
    fun buildViewForSeat(viewerSeat: Int): PlayerGameView {
        val mySeat = seats[viewerSeat]
        val publicPlayers = seats.map { s ->
            PublicPlayerInfo(
                seatIndex = s.seatIndex,
                name = s.name,
                isBot = s.isBot,
                isConnected = s.isConnected,
                cardCount = s.hand.size,
                declaredTek = s.declaredTek && s.hand.size == 1,
                isCurrentTurn = !isGameOver && s.seatIndex == currentTurnSeat
            )
        }

        val standings = if (isGameOver) computeStandings() else emptyList()

        return PlayerGameView(
            mySeatIndex = viewerSeat,
            myHand = mySeat.hand.toList(),
            myTekArmed = mySeat.tekArmed,
            players = publicPlayers,
            topDiscard = topDiscard,
            activeSuit = activeSuit,
            drawPileCount = drawPile.size,
            currentTurnSeat = currentTurnSeat,
            direction = direction,
            pendingDrawCount = pendingDrawCount,
            hasDrawnThisTurn = if (viewerSeat == currentTurnSeat) hasDrawnThisTurn else false,
            lastDrawnCardId = if (viewerSeat == currentTurnSeat) lastDrawnCardId else null,
            statusBanner = statusBanner,
            recentEvents = eventLog.toList(),
            winnerSeatIndex = winnerSeatIndex,
            standings = standings
        )
    }

    fun nextSeatIndex(steps: Int = 1): Int {
        return (currentTurnSeat + direction.stepDelta * steps).mod(4)
    }

    private fun advanceTurn(steps: Int) {
        currentTurnSeat = nextSeatIndex(steps)
        hasDrawnThisTurn = false
        lastDrawnCardId = null
    }

    private fun drawCardsIntoHand(seat: SeatState, count: Int): List<Card> {
        val drawn = mutableListOf<Card>()
        repeat(count) {
            if (drawPile.isEmpty()) {
                reshuffleDiscardIntoDraw()
            }
            if (drawPile.isNotEmpty()) {
                drawn.add(drawPile.removeAt(0))
            }
        }
        seat.hand.addAll(drawn)
        return drawn
    }

    private fun reshuffleDiscardIntoDraw() {
        if (discardPile.size <= 1) return
        val top = discardPile.removeAt(discardPile.lastIndex)
        drawPile.addAll(discardPile.shuffled(random))
        discardPile.clear()
        discardPile.add(top)
        pushEvent(
            trText(
                "🔄 Reshuffled discard pile into draw deck (${drawPile.size} cards).",
                "🔄 Yerdeki kartlar karıştırılıp desteye eklendi (${drawPile.size} kart).",
                "🔄 Ablagestapel neu gemischt (${drawPile.size} Karten).",
                "🔄 Défausse remélangée dans la pioche (${drawPile.size} cartes).",
                "🔄 Descarte barajado de nuevo en el mazo (${drawPile.size} cartas).",
                "🔄 弃牌堆已重新洗入摸牌堆（${drawPile.size} 张牌）。"
            )
        )
    }

    private fun matchAlreadyOverText(): String = trText(
        "Match is already over.",
        "Maç zaten bitti.",
        "Das Spiel ist bereits beendet.",
        "La partie est déjà terminée.",
        "La partida ya terminó.",
        "对局已结束。"
    )

    private fun notYourTurnText(): String = trText(
        "It is not your turn.",
        "Sıra sizde değil.",
        "Du bist nicht am Zug.",
        "Ce n'est pas votre tour.",
        "No es tu turno.",
        "还没轮到你。"
    )

    private fun computeStandings(): List<PlayerStanding> {
        val sorted = seats.sortedWith(
            compareBy<SeatState> { if (it.seatIndex == winnerSeatIndex) 0 else 1 }
                .thenBy { it.hand.size }
                .thenBy { s -> s.hand.sumOf { it.rank.pointValue } }
        )
        return sorted.mapIndexed { idx, s ->
            PlayerStanding(
                rankPosition = idx + 1,
                seatIndex = s.seatIndex,
                name = s.name,
                isBot = s.isBot,
                remainingCards = s.hand.size,
                handPenaltyPoints = s.hand.sumOf { it.rank.pointValue }
            )
        }
    }

    private fun mostCommonSuitInHand(hand: List<Card>): Suit {
        val nonJacks = hand.filter { it.rank != Rank.JACK }
        val pool = nonJacks.ifEmpty { hand }
        if (pool.isEmpty()) return Suit.SPADES
        return Suit.entries.maxByOrNull { s -> pool.count { it.suit == s } } ?: Suit.SPADES
    }

    private fun sortHand(hand: MutableList<Card>) {
        hand.sortWith(compareBy<Card> { it.suit.ordinal }.thenBy { it.rank.ordinal })
    }

    private fun pushEvent(text: String) {
        if (eventLog.size >= 12) {
            eventLog.removeFirst()
        }
        eventLog.addLast(text)
    }
}

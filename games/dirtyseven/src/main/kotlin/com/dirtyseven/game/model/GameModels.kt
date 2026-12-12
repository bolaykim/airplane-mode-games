package com.dirtyseven.game.model

import androidx.compose.runtime.Composable
import com.airplanemodegames.i18n.tr
import com.airplanemodegames.i18n.trText
import kotlinx.serialization.Serializable

@Serializable
enum class Suit(val symbol: String, val displayName: String, val isRed: Boolean) {
    CLUBS("♣", "Clubs", false),
    DIAMONDS("♦", "Diamonds", true),
    HEARTS("♥", "Hearts", true),
    SPADES("♠", "Spades", false);

    val localizedName: String
        get() = when (this) {
            CLUBS -> trText("Clubs", "Sinek", "Kreuz", "Trèfle", "Tréboles", "梅花")
            DIAMONDS -> trText("Diamonds", "Karo", "Karo", "Carreau", "Diamantes", "方块")
            HEARTS -> trText("Hearts", "Kupa", "Herz", "Cœur", "Corazones", "红桃")
            SPADES -> trText("Spades", "Maça", "Pik", "Pique", "Picas", "黑桃")
        }

    @Composable
    fun uiName(): String = when (this) {
        CLUBS -> tr("Clubs", "Sinek", "Kreuz", "Trèfle", "Tréboles", "梅花")
        DIAMONDS -> tr("Diamonds", "Karo", "Karo", "Carreau", "Diamantes", "方块")
        HEARTS -> tr("Hearts", "Kupa", "Herz", "Cœur", "Corazones", "红桃")
        SPADES -> tr("Spades", "Maça", "Pik", "Pique", "Picas", "黑桃")
    }
}

@Serializable
enum class Rank(val label: String, val pointValue: Int) {
    TWO("2", 2),
    THREE("3", 3),
    FOUR("4", 4),
    FIVE("5", 5),
    SIX("6", 6),
    SEVEN("7", 20),      // Dirty Seven: +3 cards (stackable)
    EIGHT("8", 8),
    NINE("9", 9),
    TEN("10", 10),       // Reverse play direction
    JACK("J", 25),       // Wild card: change active suit
    QUEEN("Q", 10),
    KING("K", 10),
    ACE("A", 15);        // Skip next player

    val isSpecial: Boolean
        get() = this == SEVEN || this == TEN || this == JACK || this == ACE
}

@Serializable
data class Card(
    val suit: Suit,
    val rank: Rank,
    val id: Int = suit.ordinal * 13 + rank.ordinal
) {
    val shortLabel: String
        get() = "${rank.label}${suit.symbol}"

    companion object {
        fun fullDeck(): List<Card> = buildList(52) {
            for (suit in Suit.entries) {
                for (rank in Rank.entries) {
                    add(Card(suit = suit, rank = rank))
                }
            }
        }
    }
}

@Serializable
enum class PlayDirection {
    CLOCKWISE,
    COUNTER_CLOCKWISE;

    fun reversed(): PlayDirection =
        if (this == CLOCKWISE) COUNTER_CLOCKWISE else CLOCKWISE

    val stepDelta: Int
        get() = if (this == CLOCKWISE) 1 else -1
}

@Serializable
enum class SeatType {
    HOST_HUMAN,
    BLUETOOTH_HUMAN,
    BOT
}

@Serializable
data class LobbySeat(
    val seatIndex: Int,
    val name: String,
    val seatType: SeatType,
    val clientAddress: String? = null,
    val isConnected: Boolean = true
)

@Serializable
data class PublicPlayerInfo(
    val seatIndex: Int,
    val name: String,
    val isBot: Boolean,
    val isConnected: Boolean,
    val cardCount: Int,
    val declaredTek: Boolean,
    val isCurrentTurn: Boolean
)

@Serializable
data class PlayerStanding(
    val rankPosition: Int,
    val seatIndex: Int,
    val name: String,
    val isBot: Boolean,
    val remainingCards: Int,
    val handPenaltyPoints: Int
)

@Serializable
data class PlayerGameView(
    val mySeatIndex: Int,
    val myHand: List<Card>,
    val myTekArmed: Boolean,
    val players: List<PublicPlayerInfo>,
    val topDiscard: Card,
    val activeSuit: Suit,
    val drawPileCount: Int,
    val currentTurnSeat: Int,
    val direction: PlayDirection,
    val pendingDrawCount: Int,
    val hasDrawnThisTurn: Boolean,
    val lastDrawnCardId: Int? = null,
    val statusBanner: String,
    val recentEvents: List<String> = emptyList(),
    val winnerSeatIndex: Int? = null,
    val standings: List<PlayerStanding> = emptyList()
)

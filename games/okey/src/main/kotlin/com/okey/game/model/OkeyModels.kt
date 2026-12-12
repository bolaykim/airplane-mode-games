package com.okey.game.model

import androidx.compose.runtime.Composable
import com.airplanemodegames.i18n.tr
import com.airplanemodegames.i18n.trText
import kotlinx.serialization.Serializable

const val RACK_COLUMNS = 15
const val RACK_ROWS = 2
const val RACK_SLOTS = RACK_COLUMNS * RACK_ROWS // 30 slots

@Serializable
enum class TileColor(val shortName: String, val turkishName: String) {
    RED("Red", "Kırmızı"),
    BLACK("Black", "Siyah"),
    BLUE("Blue", "Mavi"),
    YELLOW("Yellow", "Sarı");

    val localizedName: String
        get() = when (this) {
            RED -> trText("Red", "Kırmızı", "Rot", "Rouge", "Rojo", "红")
            BLACK -> trText("Black", "Siyah", "Schwarz", "Noir", "Negro", "黑")
            BLUE -> trText("Blue", "Mavi", "Blau", "Bleu", "Azul", "蓝")
            YELLOW -> trText("Yellow", "Sarı", "Gelb", "Jaune", "Amarillo", "黄")
        }

    val localizedShortPrefix: String
        get() = when (this) {
            RED -> trText("R", "K", "R", "R", "R", "红")
            BLACK -> trText("Bk", "Si", "S", "N", "N", "黑")
            BLUE -> trText("Bl", "M", "B", "B", "Az", "蓝")
            YELLOW -> trText("Y", "Sa", "G", "J", "Am", "黄")
        }
}

@Serializable
data class OkeyTile(
    val id: Int,
    val color: TileColor?,
    val number: Int,
    val isFakeJoker: Boolean = false
) {
    fun shortLabel(): String = if (isFakeJoker) {
        trText("False Joker", "Sahte Okey", "Falscher Joker", "Faux Joker", "Comodín falso", "假百搭")
    } else {
        "${color?.localizedShortPrefix ?: "?"}$number"
    }

    fun isRealOkey(okeyColor: TileColor, okeyNumber: Int): Boolean {
        return !isFakeJoker && color == okeyColor && number == okeyNumber
    }

    /**
     * Effective face value for meld validation:
     * - Real Okey is a wildcard (handled separately by validator).
     * - Fake Joker takes the exact color & number of the active Okey.
     */
    fun effectiveColor(okeyColor: TileColor): TileColor? =
        if (isFakeJoker) okeyColor else color

    fun effectiveNumber(okeyNumber: Int): Int =
        if (isFakeJoker) okeyNumber else number
}

@Serializable
enum class SeatType {
    HUMAN_HOST,
    HUMAN_CLIENT,
    BOT
}

@Serializable
data class LobbySeat(
    val seatIndex: Int,
    val name: String,
    val type: SeatType,
    val isConnected: Boolean
)

@Serializable
enum class TurnPhase {
    WAITING_DRAW,
    WAITING_DISCARD,
    ROUND_OVER,
    MATCH_OVER
}

@Serializable
enum class WinType(val label: String) {
    STANDARD("Normal Bitme (-2)"),
    OKEY_DISCARD("Okey Atarak Bitme (-4)"),
    SEVEN_PAIRS("Çifte Bitme (-4)");

    val localizedLabel: String
        get() = when (this) {
            STANDARD -> trText(
                "Normal Finish (-2)",
                "Normal Bitme (-2)",
                "Normaler Sieg (-2)",
                "Victoire normale (-2)",
                "Final normal (-2)",
                "普通胡牌 (-2)"
            )
            OKEY_DISCARD -> trText(
                "Okey Discard Finish (-4)",
                "Okey Atarak Bitme (-4)",
                "Sieg durch Okey-Abwurf (-4)",
                "Victoire en défaussant l'Okey (-4)",
                "Final descartando Okey (-4)",
                "打出百搭胡牌 (-4)"
            )
            SEVEN_PAIRS -> trText(
                "7 Pairs Finish (-4)",
                "Çifte Bitme (-4)",
                "7-Paare-Sieg (-4)",
                "Victoire 7 paires (-4)",
                "Final con 7 parejas (-4)",
                "七对胡牌 (-4)"
            )
        }

    @Composable
    fun uiLabel(): String = when (this) {
        STANDARD -> tr(
            "Normal Finish (-2)",
            "Normal Bitme (-2)",
            "Normaler Sieg (-2)",
            "Victoire normale (-2)",
            "Final normal (-2)",
            "普通胡牌 (-2)"
        )
        OKEY_DISCARD -> tr(
            "Okey Discard Finish (-4)",
            "Okey Atarak Bitme (-4)",
            "Sieg durch Okey-Abwurf (-4)",
            "Victoire en défaussant l'Okey (-4)",
            "Final descartando Okey (-4)",
            "打出百搭胡牌 (-4)"
        )
        SEVEN_PAIRS -> tr(
            "7 Pairs Finish (-4)",
            "Çifte Bitme (-4)",
            "7-Paare-Sieg (-4)",
            "Victoire 7 paires (-4)",
            "Final con 7 parejas (-4)",
            "七对胡牌 (-4)"
        )
    }
}

@Serializable
enum class RoundEndReason {
    PLAYER_WON,
    DRAW_PILE_EMPTY
}

@Serializable
data class OpponentSummary(
    val seatIndex: Int,
    val name: String,
    val type: SeatType,
    val isConnected: Boolean,
    val score: Int,
    val tileCount: Int,
    val discardPile: List<OkeyTile>,
    val isCurrentTurn: Boolean
)

@Serializable
data class RoundSummary(
    val roundNumber: Int,
    val endReason: RoundEndReason,
    val winnerSeat: Int? = null,
    val winnerName: String? = null,
    val winType: WinType? = null,
    val pointsDeducted: Int = 0,
    val scoresBySeat: List<Int>,
    val winningHand: List<OkeyTile> = emptyList(),
    val finishingTile: OkeyTile? = null,
    val isMatchOver: Boolean = false,
    val matchWinnerSeat: Int? = null,
    val matchWinnerName: String? = null
)

/**
 * Per-player projected game state sent by the Host to each player.
 * Never leaks other players' hidden rack tiles or the draw pile order.
 */
@Serializable
data class PlayerGameView(
    val matchNumber: Int,
    val roundNumber: Int,
    val targetStartingScore: Int,
    val viewerSeat: Int,
    val currentTurnSeat: Int,
    val phase: TurnPhase,
    val indicatorTile: OkeyTile,
    val okeyColor: TileColor,
    val okeyNumber: Int,
    val drawPileCount: Int,
    val myRack: List<OkeyTile?>,
    val myDiscardPile: List<OkeyTile>,
    val myScore: Int,
    val canClaimGosterge: Boolean,
    val gostergeClaimedBySeat: Int? = null,
    /** Ordered counter-clockwise from viewer: [rightOpponent, acrossOpponent, leftOpponent] */
    val opponents: List<OpponentSummary>,
    val lastActionText: String,
    val roundSummary: RoundSummary? = null,
    val isPassAndPlay: Boolean = false
)

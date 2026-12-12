package com.tavla.game.model

import androidx.compose.runtime.Composable
import com.airplanemodegames.i18n.AppLanguage
import com.airplanemodegames.i18n.LanguageManager
import com.airplanemodegames.i18n.tr
import com.airplanemodegames.i18n.trText
import kotlinx.serialization.Serializable

/**
 * Special point constants used in CheckerStep and UI selection:
 * - 0  = Player's Bar (Kırık Pul)
 * - 1..24 = Standard 24 Tavla points
 *   * WHITE moves 24 -> 1 (Home: 1..6)
 *   * BLACK moves 1 -> 24 (Home: 19..24)
 * - 25 = Player's Bear-Off Tray (Toplama)
 */
const val BAR_POINT = 0
const val BEAR_OFF_POINT = 25
const val CHECKERS_PER_PLAYER = 15

@Serializable
enum class CheckerColor(
    val displayName: String,
    val turkishLabel: String,
    val seatIndex: Int
) {
    WHITE("Ivory (White)", "Beyaz", 0),
    BLACK("Walnut (Black)", "Siyah", 1);

    fun opponent(): CheckerColor = if (this == WHITE) BLACK else WHITE

    val localizedLabel: String
        get() = when (this) {
            WHITE -> trText("White", "Beyaz", "Weiß", "Blanc", "Blanco", "白棋")
            BLACK -> trText("Black", "Siyah", "Schwarz", "Noir", "Negro", "黑棋")
        }

    @Composable
    fun uiLabel(): String = when (this) {
        WHITE -> tr("White", "Beyaz", "Weiß", "Blanc", "Blanco", "白棋")
        BLACK -> tr("Black", "Siyah", "Schwarz", "Noir", "Negro", "黑棋")
    }

    companion object {
        fun forSeat(seatIndex: Int): CheckerColor =
            if (seatIndex == 0) WHITE else BLACK
    }
}

@Serializable
enum class SeatType {
    HOST_HUMAN,
    LOCAL_HUMAN,
    BLUETOOTH_HUMAN,
    BOT
}

@Serializable
data class LobbySeat(
    val seatIndex: Int,
    val name: String,
    val color: CheckerColor,
    val seatType: SeatType,
    val clientAddress: String? = null,
    val isConnected: Boolean = true
)

@Serializable
enum class TurnPhase {
    WAITING_FOR_ROLL,
    MOVING,
    BLOCKED_NO_MOVES,
    ROUND_OVER,
    MATCH_OVER
}

@Serializable
enum class WinType(val pointsAwarded: Int, val label: String, val description: String) {
    NORMAL(1, "Oyun (+1 pt)", "Standard win"),
    MARS(2, "Mars! (+2 pts)", "Opponent bore off 0 checkers"),
    KAPALI_MARS(3, "Kapalı Mars! (+3 pts)", "Mars with checker trapped on Bar or in Winner's Home");

    val localizedLabel: String
        get() = when (this) {
            NORMAL -> trText(
                "Normal (+1 pt)",
                "Oyun (+1 puan)",
                "Normal (+1 Pkt.)",
                "Normal (+1 pt)",
                "Normal (+1 pt)",
                "普通胜 (+1 分)"
            )
            MARS -> trText(
                "Gammon / Mars! (+2 pts)",
                "Mars! (+2 puan)",
                "Mars / Gammon! (+2 Pkt.)",
                "Mars / Gammon ! (+2 pts)",
                "¡Mars / Gammon! (+2 pts)",
                "完胜 Mars！(+2 分)"
            )
            KAPALI_MARS -> trText(
                "Backgammon! (+3 pts)",
                "Kapalı Mars! (+3 puan)",
                "Backgammon! (+3 Pkt.)",
                "Backgammon ! (+3 pts)",
                "¡Backgammon! (+3 pts)",
                "大完胜 Backgammon！(+3 分)"
            )
        }

    @Composable
    fun uiLabel(): String = when (this) {
        NORMAL -> tr(
            "Normal (+1 pt)",
            "Oyun (+1 puan)",
            "Normal (+1 Pkt.)",
            "Normal (+1 pt)",
            "Normal (+1 pt)",
            "普通胜 (+1 分)"
        )
        MARS -> tr(
            "Gammon / Mars! (+2 pts)",
            "Mars! (+2 puan)",
            "Mars / Gammon! (+2 Pkt.)",
            "Mars / Gammon ! (+2 pts)",
            "¡Mars / Gammon! (+2 pts)",
            "完胜 Mars！(+2 分)"
        )
        KAPALI_MARS -> tr(
            "Backgammon! (+3 pts)",
            "Kapalı Mars! (+3 puan)",
            "Backgammon! (+3 Pkt.)",
            "Backgammon ! (+3 pts)",
            "¡Backgammon! (+3 pts)",
            "大完胜 Backgammon！(+3 分)"
        )
    }
}

@Serializable
data class CheckerStep(
    val fromPoint: Int,
    val toPoint: Int,
    val dieUsed: Int,
    val hitsBlot: Boolean = false
)

/**
 * Represents either a single-die move or a multi-die combined move chain for a single checker
 * starting at `fromPoint` and finishing at `toPoint`.
 */
@Serializable
data class CompoundMoveOption(
    val fromPoint: Int,
    val toPoint: Int,
    val steps: List<CheckerStep>,
    val diceUsed: List<Int>,
    val hitsAnyBlot: Boolean = false
) {
    val isMultiDie: Boolean
        get() = steps.size > 1

    val badgeLabel: String
        get() = diceUsed.joinToString("+")
}

@Serializable
data class DiceRollInfo(
    val die1: Int,
    val die2: Int,
    val turkishCallout: String,
    val remainingDice: List<Int>,
    val usedDice: List<Int>
) {
    val isDoubles: Boolean
        get() = die1 == die2

    fun localizedCallout(lang: AppLanguage = LanguageManager.current): String {
        if (lang == AppLanguage.TURKISH) return turkishCallout
        val high = maxOf(die1, die2)
        val low = minOf(die1, die2)
        return if (die1 == die2) {
            trText(
                en = "Double $die1!",
                tr = turkishCallout,
                de = "${die1}er-Pasch!",
                fr = "Double $die1 !",
                es = "¡Doble $die1!",
                zh = "双 $die1！",
                lang = lang
            )
        } else {
            "$high - $low"
        }
    }

    companion object {
        fun calloutFor(d1: Int, d2: Int): String {
            val high = maxOf(d1, d2)
            val low = minOf(d1, d2)
            return when (high to low) {
                1 to 1 -> "Hep Yek"
                2 to 2 -> "Dübara"
                3 to 3 -> "Düse"
                4 to 4 -> "Dört Cihar"
                5 to 5 -> "Dübeş"
                6 to 6 -> "Düşeş!"
                6 to 5 -> "Şeş Beş"
                6 to 4 -> "Şeş Cihar"
                6 to 3 -> "Şeş Üç"
                6 to 2 -> "Şeş İki"
                6 to 1 -> "Şeş Yek"
                5 to 4 -> "Beş Dört"
                5 to 3 -> "Pencü Se"
                5 to 2 -> "Beş İki"
                5 to 1 -> "Beş Yek"
                4 to 3 -> "Cihar-ü Se"
                4 to 2 -> "Cihar-ı Dü"
                4 to 1 -> "Cihar-ı Yek"
                3 to 2 -> "Seba-i Dü"
                3 to 1 -> "Se Yek"
                2 to 1 -> "İki Bir"
                else -> "$high-$low"
            }
        }
    }
}

@Serializable
data class PublicPlayerInfo(
    val seatIndex: Int,
    val name: String,
    val color: CheckerColor,
    val isBot: Boolean,
    val isConnected: Boolean,
    val matchScore: Int,
    val barCount: Int,
    val borneOffCount: Int,
    val pipCount: Int,
    val isCurrentTurn: Boolean
)

@Serializable
data class RoundResultSummary(
    val roundNumber: Int,
    val winnerSeat: Int,
    val winnerName: String,
    val winType: WinType,
    val pointsEarned: Int,
    val whiteScore: Int,
    val blackScore: Int,
    val targetScore: Int,
    val isMatchFinished: Boolean
)

/**
 * Complete synchronized board & match view delivered to Host, Bluetooth Client, Solo, or Pass-and-Play UI.
 *
 * `points` has 24 integers (index 0 = Point 1, index 23 = Point 24):
 * - Positive (+N) = N WHITE checkers
 * - Negative (-N) = N BLACK checkers
 * - Zero (0) = Empty point
 */
@Serializable
data class PlayerGameView(
    val mySeatIndex: Int,
    val isPassAndPlay: Boolean = false,
    val roundNumber: Int,
    val targetScore: Int,
    val phase: TurnPhase,
    val currentTurnSeat: Int,
    val players: List<PublicPlayerInfo>,
    val points: List<Int>,
    val whiteBar: Int,
    val blackBar: Int,
    val whiteBorneOff: Int,
    val blackBorneOff: Int,
    val diceRoll: DiceRollInfo? = null,
    val legalSteps: List<CheckerStep> = emptyList(),
    val compoundMoves: List<CompoundMoveOption> = emptyList(),
    val canUndoTurnStep: Boolean = false,
    val lastTurnSteps: List<CheckerStep> = emptyList(),
    val statusBanner: String,
    val roundSummary: RoundResultSummary? = null
)

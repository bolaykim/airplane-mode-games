package com.battleship.game.model

import androidx.compose.runtime.Composable
import com.airplanemodegames.i18n.AppLanguage
import com.airplanemodegames.i18n.LanguageManager
import com.airplanemodegames.i18n.tr
import com.airplanemodegames.i18n.trText
import kotlinx.serialization.Serializable

fun localizeShipName(canonicalName: String, lang: AppLanguage = LanguageManager.current): String =
    when (canonicalName) {
        "Carrier" -> trText("Carrier", "Uçak Gemisi", "Flugzeugträger", "Porte-avions", "Portaaviones", "航空母舰", lang)
        "Battleship" -> trText("Battleship", "Zırhlı", "Schlachtschiff", "Cuirassé", "Acorazado", "战列舰", lang)
        "Cruiser" -> trText("Cruiser", "Kruvazör", "Kreuzer", "Croiseur", "Crucero", "巡洋舰", lang)
        "Submarine" -> trText("Submarine", "Denizaltı", "U-Boot", "Sous-marin", "Submarino", "潜艇", lang)
        "Destroyer" -> trText("Destroyer", "Muhrip", "Zerstörer", "Destroyer", "Destructor", "驱逐舰", lang)
        "Patrol" -> trText("Patrol", "Hücumbot", "Patrouillenboot", "Patrouilleur", "Patrullera", "巡逻艇", lang)
        else -> canonicalName
    }

@Composable
fun uiShipName(canonicalName: String): String = when (canonicalName) {
    "Carrier" -> tr("Carrier", "Uçak Gemisi", "Flugzeugträger", "Porte-avions", "Portaaviones", "航空母舰")
    "Battleship" -> tr("Battleship", "Zırhlı", "Schlachtschiff", "Cuirassé", "Acorazado", "战列舰")
    "Cruiser" -> tr("Cruiser", "Kruvazör", "Kreuzer", "Croiseur", "Crucero", "巡洋舰")
    "Submarine" -> tr("Submarine", "Denizaltı", "U-Boot", "Sous-marin", "Submarino", "潜艇")
    "Destroyer" -> tr("Destroyer", "Muhrip", "Zerstörer", "Destroyer", "Destructor", "驱逐舰")
    "Patrol" -> tr("Patrol", "Hücumbot", "Patrouillenboot", "Patrouilleur", "Patrullera", "巡逻艇")
    else -> canonicalName
}

private val DEFAULT_NAVAL_BOT_NAMES = setOf(
    "Naval AI",
    "Deniz YZ",
    "Marine-KI",
    "IA Navale",
    "IA Naval",
    "海战 AI"
)

fun defaultNavalBotName(lang: AppLanguage = LanguageManager.current): String =
    trText("Naval AI", "Deniz YZ", "Marine-KI", "IA Navale", "IA Naval", "海战 AI", lang)

@Composable
fun uiNavalBotName(rawName: String): String =
    if (rawName in DEFAULT_NAVAL_BOT_NAMES) {
        tr("Naval AI", "Deniz YZ", "Marine-KI", "IA Navale", "IA Naval", "海战 AI")
    } else {
        rawName
    }

@Serializable
data class ShipSpec(
    val id: Int,
    val name: String,
    val size: Int
)

@Serializable
enum class NavalGridPreset(
    val label: String,
    val gridSize: Int,
    val fleet: List<ShipSpec>
) {
    QUICK_8(
        label = "8×8 Quick",
        gridSize = 8,
        fleet = listOf(
            ShipSpec(0, "Carrier", 4),
            ShipSpec(1, "Cruiser", 3),
            ShipSpec(2, "Submarine", 3),
            ShipSpec(3, "Patrol", 2)
        )
    ),
    CLASSIC_10(
        label = "10×10 Classic",
        gridSize = 10,
        fleet = listOf(
            ShipSpec(0, "Carrier", 5),
            ShipSpec(1, "Battleship", 4),
            ShipSpec(2, "Cruiser", 3),
            ShipSpec(3, "Submarine", 3),
            ShipSpec(4, "Destroyer", 2)
        )
    );

    val localizedLabel: String
        get() = localizedLabel(LanguageManager.current)

    fun localizedLabel(lang: AppLanguage): String = when (this) {
        QUICK_8 -> trText("8×8 Quick", "8×8 Hızlı", "8×8 Schnell", "8×8 Rapide", "8×8 Rápido", "8×8 快速", lang)
        CLASSIC_10 -> trText("10×10 Classic", "10×10 Klasik", "10×10 Klassisch", "10×10 Classique", "10×10 Clásico", "10×10 经典", lang)
    }

    @Composable
    fun uiLabel(): String = when (this) {
        QUICK_8 -> tr("8×8 Quick", "8×8 Hızlı", "8×8 Schnell", "8×8 Rapide", "8×8 Rápido", "8×8 快速")
        CLASSIC_10 -> tr("10×10 Classic", "10×10 Klasik", "10×10 Klassisch", "10×10 Classique", "10×10 Clásico", "10×10 经典")
    }

    fun localizedShipNameFor(shipId: Int, fallbackName: String, lang: AppLanguage = LanguageManager.current): String {
        val canonical = fleet.find { it.id == shipId }?.name ?: fallbackName
        return localizeShipName(canonical, lang)
    }

    @Composable
    fun uiShipNameFor(shipId: Int, fallbackName: String): String {
        val canonical = fleet.find { it.id == shipId }?.name ?: fallbackName
        return uiShipName(canonical)
    }
}

@Serializable
data class PlacedShip(
    val id: Int,
    val name: String,
    val size: Int,
    val row: Int,
    val col: Int,
    val horizontal: Boolean
) {
    fun occupiedCells(): List<Pair<Int, Int>> = List(size) { offset ->
        if (horizontal) row to (col + offset) else (row + offset) to col
    }
}

@Serializable
enum class ShotState {
    UNTARGETED,
    MISS,
    HIT,
    SUNK
}

@Serializable
enum class MatchPhase {
    FLEET_SETUP,
    BATTLE,
    GAME_OVER
}

@Serializable
enum class NavalSeatType {
    HOST_HUMAN,
    LOCAL_HUMAN,
    BLUETOOTH_HUMAN,
    BOT
}

@Serializable
data class NavalLobbySeat(
    val seatIndex: Int,
    val name: String,
    val seatType: NavalSeatType
)

@Serializable
data class ShipHealthBadge(
    val id: Int,
    val name: String,
    val size: Int,
    val isSunk: Boolean
)

@Serializable
data class PublicCommanderInfo(
    val seatIndex: Int,
    val name: String,
    val isBot: Boolean,
    val fleetReady: Boolean,
    val shipsRemaining: Int,
    val totalShips: Int,
    val isCurrentTurn: Boolean
)

@Serializable
data class BattleshipGameView(
    val preset: NavalGridPreset,
    val gridSize: Int,
    val phase: MatchPhase,
    val mySeatIndex: Int,
    val currentTurnSeat: Int,
    val isPassAndPlay: Boolean,
    val bonusShotActive: Boolean,
    val lastShotRow: Int? = null,
    val lastShotCol: Int? = null,
    val lastShotBanner: String? = null,
    val winnerSeat: Int? = null,
    val commanders: List<PublicCommanderInfo>,
    val myShips: List<PlacedShip>,
    val incomingShotsOnMe: List<List<ShotState>>,
    val enemyRadar: List<List<ShotState>>,
    val sunkEnemyShips: List<PlacedShip>,
    val enemyFleetHealth: List<ShipHealthBadge>
)

package com.battleship.game.bluetooth

import com.battleship.game.model.BattleshipGameView
import com.battleship.game.model.NavalGridPreset
import com.battleship.game.model.NavalLobbySeat
import com.battleship.game.model.PlacedShip
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object WireJson {
    val format = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "packetType"
    }

    fun encode(packet: WirePacket): String = format.encodeToString(WirePacket.serializer(), packet)

    fun decode(line: String): WirePacket = format.decodeFromString(WirePacket.serializer(), line)
}

@Serializable
sealed interface WirePacket {
    @Serializable
    @SerialName("join_hello")
    data class JoinHello(
        val playerName: String,
        val protocolVersion: Int = 1
    ) : WirePacket

    @Serializable
    @SerialName("join_rejected")
    data class JoinRejected(
        val reason: String
    ) : WirePacket

    @Serializable
    @SerialName("lobby_update")
    data class LobbyUpdate(
        val hostName: String,
        val assignedSeat: Int,
        val preset: NavalGridPreset,
        val seats: List<NavalLobbySeat>
    ) : WirePacket

    @Serializable
    @SerialName("game_state")
    data class GameStateUpdate(
        val view: BattleshipGameView
    ) : WirePacket

    @Serializable
    @SerialName("submit_fleet")
    data class SubmitFleetRequest(
        val ships: List<PlacedShip>
    ) : WirePacket

    @Serializable
    @SerialName("fire_torpedo")
    data class FireTorpedoRequest(
        val row: Int,
        val col: Int
    ) : WirePacket

    @Serializable
    @SerialName("back_to_lobby")
    data object BackToLobby : WirePacket

    @Serializable
    @SerialName("disconnect_notice")
    data class DisconnectNotice(
        val reason: String
    ) : WirePacket
}

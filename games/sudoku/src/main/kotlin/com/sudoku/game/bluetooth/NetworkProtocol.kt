package com.sudoku.game.bluetooth

import com.sudoku.game.model.DuelLobbySeat
import com.sudoku.game.model.SudokuDifficulty
import com.sudoku.game.model.SudokuDuelView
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
        val difficulty: SudokuDifficulty,
        val seats: List<DuelLobbySeat>
    ) : WirePacket

    @Serializable
    @SerialName("game_state")
    data class GameStateUpdate(
        val view: SudokuDuelView
    ) : WirePacket

    @Serializable
    @SerialName("place_digit")
    data class PlaceDigitRequest(
        val row: Int,
        val col: Int,
        val digit: Int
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

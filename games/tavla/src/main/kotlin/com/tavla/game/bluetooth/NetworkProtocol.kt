package com.tavla.game.bluetooth

import com.tavla.game.model.CheckerStep
import com.tavla.game.model.LobbySeat
import com.tavla.game.model.PlayerGameView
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
        val targetScore: Int,
        val seats: List<LobbySeat>
    ) : WirePacket

    @Serializable
    @SerialName("game_state")
    data class GameStateUpdate(
        val view: PlayerGameView
    ) : WirePacket

    @Serializable
    @SerialName("action_request")
    data class ActionRequest(
        val action: ClientActionDto
    ) : WirePacket

    @Serializable
    @SerialName("action_error")
    data class ActionError(
        val message: String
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

@Serializable
sealed interface ClientActionDto {
    @Serializable
    @SerialName("roll_dice")
    data object RollDice : ClientActionDto

    @Serializable
    @SerialName("move_checker")
    data class MoveChecker(
        val fromPoint: Int,
        val toPoint: Int,
        val dieUsed: Int? = null
    ) : ClientActionDto

    @Serializable
    @SerialName("move_checker_chain")
    data class MoveCheckerChain(
        val steps: List<CheckerStep>
    ) : ClientActionDto

    @Serializable
    @SerialName("undo_step")
    data object UndoStep : ClientActionDto

    @Serializable
    @SerialName("pass_blocked")
    data object PassBlockedTurn : ClientActionDto
}

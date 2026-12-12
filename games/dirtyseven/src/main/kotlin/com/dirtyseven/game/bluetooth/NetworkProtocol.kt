package com.dirtyseven.game.bluetooth

import com.dirtyseven.game.model.LobbySeat
import com.dirtyseven.game.model.PlayerGameView
import com.dirtyseven.game.model.Suit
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
    @SerialName("play_card")
    data class PlayCard(
        val cardId: Int,
        val chosenSuit: Suit? = null,
        val callTekInline: Boolean = false
    ) : ClientActionDto

    @Serializable
    @SerialName("draw_or_penalty")
    data object DrawOrPenalty : ClientActionDto

    @Serializable
    @SerialName("pass_turn")
    data object PassTurn : ClientActionDto

    @Serializable
    @SerialName("set_tek_armed")
    data class SetTekArmed(
        val armed: Boolean
    ) : ClientActionDto
}

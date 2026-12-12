package com.okey.game.bluetooth

import com.okey.game.model.LobbySeat
import com.okey.game.model.PlayerGameView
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
    @SerialName("draw_pile")
    data object DrawFromPile : ClientActionDto

    @Serializable
    @SerialName("draw_left_discard")
    data object DrawFromLeftDiscard : ClientActionDto

    @Serializable
    @SerialName("discard_tile")
    data class DiscardTile(val tileId: Int) : ClientActionDto

    @Serializable
    @SerialName("finish_with_tile")
    data class FinishWithTile(val tileId: Int) : ClientActionDto

    @Serializable
    @SerialName("claim_gosterge")
    data object ClaimGosterge : ClientActionDto

    @Serializable
    @SerialName("move_rack_tile")
    data class MoveRackTile(val fromSlot: Int, val toSlot: Int) : ClientActionDto

    @Serializable
    @SerialName("auto_arrange")
    data class AutoArrange(val pairsMode: Boolean) : ClientActionDto
}

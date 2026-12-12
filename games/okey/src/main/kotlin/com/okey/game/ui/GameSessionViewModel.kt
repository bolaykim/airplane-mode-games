package com.okey.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.airplanemodegames.i18n.trText
import com.okey.game.bluetooth.BluetoothTransportManager
import com.okey.game.bluetooth.ClientActionDto
import com.okey.game.bluetooth.DiscoveredBluetoothDevice
import com.okey.game.bluetooth.WirePacket
import com.okey.game.bot.OkeyBot
import com.okey.game.engine.OkeyEngine
import com.okey.game.engine.OkeyHandValidator
import com.okey.game.model.LobbySeat
import com.okey.game.model.PlayerGameView
import com.okey.game.model.SeatType
import com.okey.game.model.TurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    HOST_LOBBY,
    JOIN_LOBBY,
    GAME_BOARD
}

enum class SessionRole {
    NONE,
    SOLO_HOST,
    PASS_AND_PLAY,
    BLUETOOTH_HOST,
    BLUETOOTH_CLIENT
}

data class ConnectedClientSeat(
    val address: String,
    val seatIndex: Int,
    var name: String
)

data class SessionUiState(
    val screen: AppScreen = AppScreen.HOME,
    val role: SessionRole = SessionRole.NONE,
    val playerName: String = "",
    val passAndPlayCount: Int = 2,
    val targetStartingScore: Int = 20,
    val lobbySeats: List<LobbySeat> = emptyList(),
    val assignedSeat: Int = 0,
    val isConnectingClient: Boolean = false,
    val connectedHostName: String? = null,
    val gameView: PlayerGameView? = null,
    val selectedSlot: Int? = null,
    val passAndPlayCurtainSeat: Int? = null,
    val toastMessage: String? = null,
    val showRulesSheet: Boolean = false,
    val bluetoothSupported: Boolean = true,
    val bluetoothEnabled: Boolean = false,
    val isScanningDevices: Boolean = false,
    val discoveredDevices: List<DiscoveredBluetoothDevice> = emptyList()
)

class GameSessionViewModel(application: Application) : AndroidViewModel(application) {

    val transport = BluetoothTransportManager(application.applicationContext)

    private val engine = OkeyEngine()
    private val botAi = OkeyBot()

    private val connectedClients = mutableMapOf<String, ConnectedClientSeat>()
    private var botTurnJob: Job? = null
    private var matchCounter: Int = 0

    private val _coreState = MutableStateFlow(
        SessionUiState(
            playerName = transport.getLocalDeviceName().take(16),
            bluetoothSupported = transport.isBluetoothSupported(),
            bluetoothEnabled = transport.isBluetoothEnabled.value
        )
    )

    val uiState: StateFlow<SessionUiState> = combine(
        _coreState,
        transport.isBluetoothEnabled,
        transport.isScanning,
        transport.devices
    ) { core, btEnabled, scanning, devices ->
        core.copy(
            bluetoothEnabled = btEnabled,
            isScanningDevices = scanning,
            discoveredDevices = devices
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _coreState.value
    )

    init {
        observeTransportEvents()
    }

    fun updatePlayerName(newName: String) {
        val cleaned = newName.take(18)
        _coreState.update { it.copy(playerName = cleaned) }
        if (_coreState.value.role == SessionRole.BLUETOOTH_HOST && _coreState.value.screen == AppScreen.HOST_LOBBY) {
            rebuildAndBroadcastLobby()
        }
    }

    fun updateTargetStartingScore(points: Int) {
        val valid = points.coerceIn(5, 40)
        _coreState.update { it.copy(targetStartingScore = valid) }
        if (_coreState.value.role == SessionRole.BLUETOOTH_HOST && _coreState.value.screen == AppScreen.HOST_LOBBY) {
            rebuildAndBroadcastLobby()
        }
    }

    fun updatePassAndPlayCount(count: Int) {
        _coreState.update { it.copy(passAndPlayCount = count.coerceIn(2, 4)) }
    }

    fun toggleRulesSheet(show: Boolean) {
        _coreState.update { it.copy(showRulesSheet = show) }
    }

    fun dismissToast() {
        _coreState.update { it.copy(toastMessage = null) }
    }

    fun onPermissionsResult() {
        transport.refreshBluetoothState()
        if (BluetoothTransportManager.isDefaultPassengerName(_coreState.value.playerName)) {
            _coreState.update { it.copy(playerName = transport.getLocalDeviceName().take(16)) }
        }
    }

    private fun localizedBotNames(): List<String> = listOf(
        trText("Bot Ayşe", "Bot Ayşe", "Bot Ayşe", "Bot Ayşe", "Bot Ayşe", "AI 艾谢"),
        trText("Bot Mehmet", "Bot Mehmet", "Bot Mehmet", "Bot Mehmet", "Bot Mehmet", "AI 穆罕默德"),
        trText("Bot Zeynep", "Bot Zeynep", "Bot Zeynep", "Bot Zeynep", "Bot Zeynep", "AI 泽伊内普")
    )

    private fun playerNumberName(num: Int): String = trText(
        "Player $num",
        "Oyuncu $num",
        "Spieler $num",
        "Joueur $num",
        "Jugador $num",
        "玩家 $num"
    )

    fun startSoloMatch() {
        botTurnJob?.cancel()
        transport.stopAll()
        connectedClients.clear()

        val name = _coreState.value.playerName.ifBlank {
            trText("You", "Sen", "Du", "Vous", "Tú", "你")
        }
        val bots = localizedBotNames()
        val seats = listOf(
            LobbySeat(0, name, SeatType.HUMAN_HOST, true),
            LobbySeat(1, bots[0], SeatType.BOT, true),
            LobbySeat(2, bots[1], SeatType.BOT, true),
            LobbySeat(3, bots[2], SeatType.BOT, true)
        )
        matchCounter++
        engine.startNewMatch(seats, _coreState.value.targetStartingScore, matchCounter)
        _coreState.update {
            it.copy(
                role = SessionRole.SOLO_HOST,
                screen = AppScreen.GAME_BOARD,
                lobbySeats = seats,
                assignedSeat = 0,
                selectedSlot = null,
                passAndPlayCurtainSeat = null,
                gameView = engine.projectViewForSeat(0)
            )
        }
        scheduleBotTurnIfNeeded()
    }

    fun startPassAndPlayMatch() {
        botTurnJob?.cancel()
        transport.stopAll()
        connectedClients.clear()

        val humanCount = _coreState.value.passAndPlayCount.coerceIn(2, 4)
        val hostName = _coreState.value.playerName.ifBlank { playerNumberName(1) }
        val botNames = localizedBotNames()
        val seats = (0 until 4).map { idx ->
            when {
                idx == 0 -> LobbySeat(0, hostName, SeatType.HUMAN_HOST, true)
                idx < humanCount -> LobbySeat(idx, playerNumberName(idx + 1), SeatType.HUMAN_HOST, true)
                else -> LobbySeat(idx, botNames[idx - 1], SeatType.BOT, true)
            }
        }
        matchCounter++
        engine.startNewMatch(seats, _coreState.value.targetStartingScore, matchCounter)
        val starter = engine.currentTurnSeat
        _coreState.update {
            it.copy(
                role = SessionRole.PASS_AND_PLAY,
                screen = AppScreen.GAME_BOARD,
                lobbySeats = seats,
                assignedSeat = starter,
                selectedSlot = null,
                passAndPlayCurtainSeat = starter,
                gameView = engine.projectViewForSeat(starter, isPassAndPlay = true)
            )
        }
        scheduleBotTurnIfNeeded()
    }

    fun revealPassAndPlaySeat() {
        _coreState.update { it.copy(passAndPlayCurtainSeat = null) }
    }

    fun openHostLobby() {
        botTurnJob?.cancel()
        connectedClients.clear()
        transport.refreshBluetoothState()
        transport.startHostServer(maxClients = 3)
        _coreState.update {
            it.copy(
                role = SessionRole.BLUETOOTH_HOST,
                screen = AppScreen.HOST_LOBBY,
                assignedSeat = 0,
                selectedSlot = null,
                passAndPlayCurtainSeat = null,
                gameView = null
            )
        }
        rebuildAndBroadcastLobby()
    }

    fun openJoinLobby() {
        botTurnJob?.cancel()
        connectedClients.clear()
        transport.stopAll()
        transport.refreshBluetoothState()
        _coreState.update {
            it.copy(
                role = SessionRole.BLUETOOTH_CLIENT,
                screen = AppScreen.JOIN_LOBBY,
                isConnectingClient = false,
                connectedHostName = null,
                selectedSlot = null,
                passAndPlayCurtainSeat = null,
                gameView = null
            )
        }
        transport.startDiscoveryScan()
    }

    fun startBluetoothScan() {
        transport.startDiscoveryScan()
    }

    fun connectToHostDevice(device: DiscoveredBluetoothDevice) {
        _coreState.update { it.copy(isConnectingClient = true) }
        transport.connectToHost(device.address)
    }

    fun startHostBluetoothMatch() {
        if (_coreState.value.role != SessionRole.BLUETOOTH_HOST) return
        val seats = buildLobbySeats()
        matchCounter++
        engine.startNewMatch(seats, _coreState.value.targetStartingScore, matchCounter)
        _coreState.update {
            it.copy(
                screen = AppScreen.GAME_BOARD,
                lobbySeats = seats,
                assignedSeat = 0,
                selectedSlot = null
            )
        }
        broadcastGameStatesToAll()
        scheduleBotTurnIfNeeded()
    }

    fun leaveToHome() {
        botTurnJob?.cancel()
        if (_coreState.value.role == SessionRole.BLUETOOTH_HOST) {
            transport.broadcastToAllClients(
                WirePacket.DisconnectNotice(
                    trText(
                        "The host left the table.",
                        "Masa sahibi oyundan ayrıldı.",
                        "Der Host hat den Tisch verlassen.",
                        "L'hôte a quitté la table.",
                        "El anfitrión abandonó la mesa.",
                        "房主已离开牌桌。"
                    )
                )
            )
        }
        transport.stopAll()
        connectedClients.clear()
        _coreState.update {
            it.copy(
                screen = AppScreen.HOME,
                role = SessionRole.NONE,
                gameView = null,
                selectedSlot = null,
                passAndPlayCurtainSeat = null,
                isConnectingClient = false,
                connectedHostName = null
            )
        }
    }

    fun returnToLobbyFromMatch() {
        botTurnJob?.cancel()
        when (_coreState.value.role) {
            SessionRole.BLUETOOTH_HOST -> {
                transport.broadcastToAllClients(WirePacket.BackToLobby)
                _coreState.update { it.copy(screen = AppScreen.HOST_LOBBY, gameView = null, selectedSlot = null) }
                rebuildAndBroadcastLobby()
            }
            SessionRole.SOLO_HOST, SessionRole.PASS_AND_PLAY -> leaveToHome()
            SessionRole.BLUETOOTH_CLIENT -> leaveToHome()
            SessionRole.NONE -> Unit
        }
    }

    fun startNextRoundOrMatch() {
        if (_coreState.value.role == SessionRole.BLUETOOTH_CLIENT) return
        val view = _coreState.value.gameView ?: return
        if (view.phase == TurnPhase.MATCH_OVER) {
            matchCounter++
            engine.startNewMatch(engine.seats, _coreState.value.targetStartingScore, matchCounter)
        } else if (view.phase == TurnPhase.ROUND_OVER) {
            engine.startNextRound()
        } else {
            return
        }
        _coreState.update { it.copy(selectedSlot = null) }
        syncAfterEngineMutation()
        scheduleBotTurnIfNeeded()
    }

    // --- Player Interactions ---

    fun onRackSlotTapped(slotIndex: Int) {
        val state = _coreState.value
        val view = state.gameView ?: return
        val selected = state.selectedSlot

        if (selected == null) {
            if (view.myRack.getOrNull(slotIndex) != null) {
                _coreState.update { it.copy(selectedSlot = slotIndex) }
            }
            return
        }

        if (selected == slotIndex) {
            _coreState.update { it.copy(selectedSlot = null) }
            return
        }

        // Move or swap tile on rack
        _coreState.update { it.copy(selectedSlot = null) }
        dispatchAction(ClientActionDto.MoveRackTile(selected, slotIndex))
    }

    fun onDrawFromPile() {
        _coreState.update { it.copy(selectedSlot = null) }
        dispatchAction(ClientActionDto.DrawFromPile)
    }

    fun onDrawFromLeftDiscard() {
        _coreState.update { it.copy(selectedSlot = null) }
        dispatchAction(ClientActionDto.DrawFromLeftDiscard)
    }

    fun onDiscardSelected() {
        val state = _coreState.value
        val view = state.gameView ?: return
        val slot = state.selectedSlot ?: return
        val tile = view.myRack.getOrNull(slot) ?: return
        _coreState.update { it.copy(selectedSlot = null) }
        dispatchAction(ClientActionDto.DiscardTile(tile.id))
    }

    fun onFinishWithSelectedOrAuto() {
        val state = _coreState.value
        val view = state.gameView ?: return
        val hand15 = view.myRack.filterNotNull()
        val winningOptions = OkeyHandValidator.findWinningDiscards(hand15, view.okeyColor, view.okeyNumber)
        if (winningOptions.isEmpty()) {
            _coreState.update {
                it.copy(
                    toastMessage = trText(
                        "Your hand isn't ready to finish yet.",
                        "Elindeki taşlar henüz bitmeye uygun değil.",
                        "Deine Steine reichen noch nicht zum Beenden.",
                        "Vos tuiles ne permettent pas encore de finir.",
                        "Tus fichas aún no están listas para cerrar.",
                        "手牌尚未满足胡牌条件。"
                    )
                )
            }
            return
        }
        val selectedTile = state.selectedSlot?.let { view.myRack.getOrNull(it) }
        val chosen = if (selectedTile != null && winningOptions.any { it.first.id == selectedTile.id }) {
            selectedTile
        } else {
            winningOptions.first().first
        }
        _coreState.update { it.copy(selectedSlot = null) }
        dispatchAction(ClientActionDto.FinishWithTile(chosen.id))
    }

    fun onClaimGosterge() {
        dispatchAction(ClientActionDto.ClaimGosterge)
    }

    fun onAutoArrange(pairsMode: Boolean) {
        _coreState.update { it.copy(selectedSlot = null) }
        dispatchAction(ClientActionDto.AutoArrange(pairsMode))
    }

    private fun dispatchAction(action: ClientActionDto) {
        val state = _coreState.value
        if (state.role == SessionRole.BLUETOOTH_CLIENT) {
            transport.sendToHost(WirePacket.ActionRequest(action))
            return
        }
        val actorSeat = if (state.role == SessionRole.PASS_AND_PLAY) {
            state.assignedSeat
        } else {
            0
        }
        applyActionOnHost(actorSeat, action)
    }

    private fun applyActionOnHost(seat: Int, action: ClientActionDto): Result<Unit> {
        val result: Result<Any> = when (action) {
            ClientActionDto.DrawFromPile -> engine.drawFromPile(seat)
            ClientActionDto.DrawFromLeftDiscard -> engine.drawFromLeftDiscard(seat)
            is ClientActionDto.DiscardTile -> engine.discardTile(seat, action.tileId)
            is ClientActionDto.FinishWithTile -> engine.finishWithTile(seat, action.tileId)
            ClientActionDto.ClaimGosterge -> engine.claimGosterge(seat)
            is ClientActionDto.MoveRackTile -> engine.moveRackTile(seat, action.fromSlot, action.toSlot)
            is ClientActionDto.AutoArrange -> {
                engine.autoArrange(seat, action.pairsMode)
                Result.success(Unit)
            }
        }
        result.onFailure { err ->
            if (seat == 0 || _coreState.value.role == SessionRole.PASS_AND_PLAY) {
                val fallback = trText(
                    "Invalid move",
                    "Geçersiz hamle",
                    "Ungültiger Zug",
                    "Coup invalide",
                    "Jugada no válida",
                    "无效操作"
                )
                _coreState.update { it.copy(toastMessage = err.message ?: fallback) }
            }
            return Result.failure(err)
        }
        syncAfterEngineMutation()
        scheduleBotTurnIfNeeded()
        return Result.success(Unit)
    }

    private fun syncAfterEngineMutation() {
        val state = _coreState.value
        when (state.role) {
            SessionRole.SOLO_HOST -> {
                _coreState.update { it.copy(gameView = engine.projectViewForSeat(0)) }
            }
            SessionRole.PASS_AND_PLAY -> {
                val activeSeat = engine.currentTurnSeat
                val seatInfo = engine.seats.getOrNull(activeSeat)
                val isHumanTurn = seatInfo != null &&
                    seatInfo.type == SeatType.HUMAN_HOST &&
                    (engine.phase == TurnPhase.WAITING_DRAW || engine.phase == TurnPhase.WAITING_DISCARD)
                val switchedPlayer = activeSeat != state.assignedSeat && isHumanTurn
                val viewSeat = if (isHumanTurn) activeSeat else state.assignedSeat
                _coreState.update {
                    it.copy(
                        assignedSeat = viewSeat,
                        passAndPlayCurtainSeat = if (switchedPlayer) activeSeat else it.passAndPlayCurtainSeat,
                        gameView = engine.projectViewForSeat(viewSeat, isPassAndPlay = true)
                    )
                }
            }
            SessionRole.BLUETOOTH_HOST -> {
                broadcastGameStatesToAll()
            }
            else -> Unit
        }
    }

    private fun broadcastGameStatesToAll() {
        _coreState.update { it.copy(gameView = engine.projectViewForSeat(0)) }
        connectedClients.values.forEach { client ->
            val view = engine.projectViewForSeat(client.seatIndex)
            transport.sendToClient(client.address, WirePacket.GameStateUpdate(view))
        }
    }

    private fun scheduleBotTurnIfNeeded() {
        botTurnJob?.cancel()
        val phase = engine.phase
        if (phase != TurnPhase.WAITING_DRAW && phase != TurnPhase.WAITING_DISCARD) return
        val seatIdx = engine.currentTurnSeat
        val seatInfo = engine.seats.getOrNull(seatIdx) ?: return
        if (seatInfo.type != SeatType.BOT) return

        botTurnJob = viewModelScope.launch {
            delay(700L)
            if (engine.currentTurnSeat != seatIdx) return@launch

            if (engine.phase == TurnPhase.WAITING_DRAW) {
                val hand14 = engine.getRackTiles(seatIdx)
                val leftTop = engine.getLeftDiscardTop(seatIdx)
                val takeLeft = botAi.shouldDrawFromLeftDiscard(
                    hand14 = hand14,
                    leftDiscardTop = leftTop,
                    okeyColor = engine.okeyColor,
                    okeyNumber = engine.okeyNumber
                )
                if (takeLeft) {
                    engine.drawFromLeftDiscard(seatIdx)
                } else {
                    engine.drawFromPile(seatIdx)
                }
                syncAfterEngineMutation()
                delay(650L)
            }

            if (engine.currentTurnSeat == seatIdx && engine.phase == TurnPhase.WAITING_DISCARD) {
                if (engine.canClaimGosterge(seatIdx)) {
                    engine.claimGosterge(seatIdx)
                    syncAfterEngineMutation()
                    delay(450L)
                }
                if (engine.phase == TurnPhase.WAITING_DISCARD) {
                    val hand15 = engine.getRackTiles(seatIdx)
                    val decision = botAi.chooseDiscardOrFinish(hand15, engine.okeyColor, engine.okeyNumber)
                    if (decision.shouldFinish) {
                        engine.finishWithTile(seatIdx, decision.tile.id)
                    } else {
                        engine.discardTile(seatIdx, decision.tile.id)
                    }
                    syncAfterEngineMutation()
                    scheduleBotTurnIfNeeded()
                }
            }
        }
    }

    // --- Bluetooth Transport Events ---

    private fun observeTransportEvents() {
        viewModelScope.launch {
            transport.events.collect { event ->
                when (event) {
                    is BluetoothTransportManager.TransportEvent.ClientSocketConnected -> {
                        val freeSeat = (1..3).firstOrNull { s ->
                            connectedClients.values.none { it.seatIndex == s }
                        }
                        if (freeSeat == null) {
                            transport.sendToClient(
                                event.address,
                                WirePacket.JoinRejected(
                                    trText(
                                        "Table is full (4/4 players).",
                                        "Masa dolu (4/4 oyuncu).",
                                        "Tisch ist voll (4/4 Spieler).",
                                        "La table est complète (4/4 joueurs).",
                                        "La mesa está llena (4/4 jugadores).",
                                        "牌桌已满（4/4 名玩家）。"
                                    )
                                )
                            )
                        } else {
                            connectedClients[event.address] = ConnectedClientSeat(
                                address = event.address,
                                seatIndex = freeSeat,
                                name = event.deviceName.take(16)
                            )
                            rebuildAndBroadcastLobby()
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.ClientDisconnected -> {
                        val removed = connectedClients.remove(event.address)
                        if (removed != null) {
                            if (_coreState.value.screen == AppScreen.HOST_LOBBY) {
                                rebuildAndBroadcastLobby()
                            } else if (_coreState.value.screen == AppScreen.GAME_BOARD) {
                                // Convert disconnected friend's seat to Smart Bot so flight game continues!
                                val botSuffix = trText("Bot", "Bot", "Bot", "Bot", "Bot", "AI")
                                val updatedSeats = engine.seats.map { seat ->
                                    if (seat.seatIndex == removed.seatIndex) {
                                        seat.copy(
                                            name = "${removed.name} ($botSuffix)",
                                            type = SeatType.BOT,
                                            isConnected = false
                                        )
                                    } else {
                                        seat
                                    }
                                }
                                engine.updateSeatsMetadata(updatedSeats)
                                _coreState.update {
                                    it.copy(
                                        lobbySeats = updatedSeats,
                                        toastMessage = trText(
                                            "${removed.name} disconnected — Bot took over.",
                                            "${removed.name} bağlantısı kesildi — Bot devraldı.",
                                            "${removed.name} getrennt — Bot hat übernommen.",
                                            "${removed.name} déconnecté — Le bot a pris le relais.",
                                            "${removed.name} se desconectó — El bot tomó el relevo.",
                                            "${removed.name} 已断开连接——AI 已接管。"
                                        )
                                    )
                                }
                                broadcastGameStatesToAll()
                                scheduleBotTurnIfNeeded()
                            }
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.PacketFromClient -> {
                        handlePacketFromClient(event.address, event.packet)
                    }

                    BluetoothTransportManager.TransportEvent.ConnectedToHost -> {
                        val myName = _coreState.value.playerName.ifBlank {
                            BluetoothTransportManager.defaultPassengerName()
                        }
                        transport.sendToHost(WirePacket.JoinHello(myName))
                    }

                    is BluetoothTransportManager.TransportEvent.DisconnectedFromHost -> {
                        if (_coreState.value.role == SessionRole.BLUETOOTH_CLIENT) {
                            _coreState.update {
                                it.copy(
                                    screen = AppScreen.HOME,
                                    role = SessionRole.NONE,
                                    isConnectingClient = false,
                                    gameView = null,
                                    toastMessage = event.reason
                                )
                            }
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.PacketFromHost -> {
                        handlePacketFromHost(event.packet)
                    }

                    is BluetoothTransportManager.TransportEvent.TransportError -> {
                        _coreState.update {
                            it.copy(
                                isConnectingClient = false,
                                toastMessage = event.message
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handlePacketFromClient(address: String, packet: WirePacket) {
        val client = connectedClients[address] ?: return
        when (packet) {
            is WirePacket.JoinHello -> {
                val friendFallback = trText("Friend", "Arkadaş", "Freund", "Ami", "Amigo", "好友")
                client.name = packet.playerName.ifBlank { friendFallback }.take(16)
                rebuildAndBroadcastLobby()
            }
            is WirePacket.ActionRequest -> {
                if (_coreState.value.screen == AppScreen.GAME_BOARD) {
                    applyActionOnHost(client.seatIndex, packet.action).onFailure { err ->
                        val fallback = trText(
                            "Invalid move",
                            "Geçersiz hamle",
                            "Ungültiger Zug",
                            "Coup invalide",
                            "Jugada no válida",
                            "无效操作"
                        )
                        transport.sendToClient(
                            address,
                            WirePacket.ActionError(err.message ?: fallback)
                        )
                    }
                }
            }
            else -> Unit
        }
    }

    private fun handlePacketFromHost(packet: WirePacket) {
        when (packet) {
            is WirePacket.JoinRejected -> {
                transport.stopAll()
                _coreState.update {
                    it.copy(
                        isConnectingClient = false,
                        toastMessage = packet.reason
                    )
                }
            }
            is WirePacket.LobbyUpdate -> {
                _coreState.update {
                    it.copy(
                        screen = AppScreen.HOST_LOBBY,
                        isConnectingClient = false,
                        connectedHostName = packet.hostName,
                        assignedSeat = packet.assignedSeat,
                        targetStartingScore = packet.targetScore,
                        lobbySeats = packet.seats
                    )
                }
            }
            is WirePacket.GameStateUpdate -> {
                _coreState.update {
                    it.copy(
                        screen = AppScreen.GAME_BOARD,
                        isConnectingClient = false,
                        assignedSeat = packet.view.viewerSeat,
                        gameView = packet.view
                    )
                }
            }
            is WirePacket.ActionError -> {
                _coreState.update { it.copy(toastMessage = packet.message) }
            }
            WirePacket.BackToLobby -> {
                _coreState.update {
                    it.copy(
                        screen = AppScreen.HOST_LOBBY,
                        gameView = null,
                        selectedSlot = null
                    )
                }
            }
            is WirePacket.DisconnectNotice -> {
                transport.stopAll()
                _coreState.update {
                    it.copy(
                        screen = AppScreen.HOME,
                        role = SessionRole.NONE,
                        gameView = null,
                        toastMessage = packet.reason
                    )
                }
            }
            else -> Unit
        }
    }

    private fun buildLobbySeats(): List<LobbySeat> {
        val hostName = _coreState.value.playerName.ifBlank {
            trText("Host", "Masa Sahibi", "Host", "Hôte", "Anfitrión", "房主")
        }
        val botNames = localizedBotNames()
        return (0 until 4).map { idx ->
            if (idx == 0) {
                LobbySeat(0, hostName, SeatType.HUMAN_HOST, true)
            } else {
                val client = connectedClients.values.firstOrNull { it.seatIndex == idx }
                if (client != null) {
                    LobbySeat(idx, client.name, SeatType.HUMAN_CLIENT, true)
                } else {
                    LobbySeat(idx, botNames[idx - 1], SeatType.BOT, true)
                }
            }
        }
    }

    private fun rebuildAndBroadcastLobby() {
        val seats = buildLobbySeats()
        val hostName = seats.first().name
        val target = _coreState.value.targetStartingScore
        _coreState.update { it.copy(lobbySeats = seats) }
        connectedClients.values.forEach { client ->
            transport.sendToClient(
                client.address,
                WirePacket.LobbyUpdate(
                    hostName = hostName,
                    assignedSeat = client.seatIndex,
                    targetScore = target,
                    seats = seats
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        botTurnJob?.cancel()
        transport.release()
    }
}

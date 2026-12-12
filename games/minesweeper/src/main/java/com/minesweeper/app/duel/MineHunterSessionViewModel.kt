package com.minesweeper.app.duel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.airplanemodegames.i18n.trText
import com.minesweeper.app.bluetooth.BluetoothTransportManager
import com.minesweeper.app.bluetooth.DiscoveredBluetoothDevice
import com.minesweeper.app.bluetooth.WirePacket
import com.minesweeper.app.game.DifficultyPreset
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MinesweeperScreenRoute {
    HOME,
    SOLO_GAME,
    HOST_LOBBY,
    JOIN_LOBBY,
    DUEL_GAME
}

enum class DuelSessionRole {
    NONE,
    PASS_AND_PLAY,
    BLUETOOTH_HOST,
    BLUETOOTH_CLIENT
}

data class MinesweeperSessionState(
    val screen: MinesweeperScreenRoute = MinesweeperScreenRoute.HOME,
    val role: DuelSessionRole = DuelSessionRole.NONE,
    val playerName: String = "Player 1",
    val selectedSize: DuelBoardSize = DuelBoardSize.MEDIUM,
    val showRulesSheet: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val isScanningDevices: Boolean = false,
    val isConnectingClient: Boolean = false,
    val connectedHostName: String? = null,
    val assignedSeat: Int = 0,
    val discoveredDevices: List<DiscoveredBluetoothDevice> = emptyList(),
    val lobbySeats: List<DuelLobbySeat> = emptyList(),
    val duelView: DuelGameView? = null,
    val toastMessage: String? = null
) {
    val soloPreset: DifficultyPreset
        get() = when (selectedSize) {
            DuelBoardSize.SMALL -> DifficultyPreset.BEGINNER
            DuelBoardSize.MEDIUM -> DifficultyPreset.INTERMEDIATE
            DuelBoardSize.LARGE -> DifficultyPreset.EXPERT
        }
}

class MineHunterSessionViewModel(application: Application) : AndroidViewModel(application) {

    val transport = BluetoothTransportManager(application.applicationContext)
    private val duelEngine = MineHunterEngine()

    private val _core = MutableStateFlow(
        MinesweeperSessionState(
            playerName = transport.getLocalDeviceName().take(16)
        )
    )

    val uiState: StateFlow<MinesweeperSessionState> = combine(
        _core,
        transport.isBluetoothEnabled,
        transport.isScanning,
        transport.devices
    ) { core, btOn, scanning, devices ->
        core.copy(
            bluetoothEnabled = btOn,
            isScanningDevices = scanning,
            discoveredDevices = devices
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = _core.value
    )

    private var connectedClientAddress: String? = null
    private var connectedClientName: String? = null
    private var botTurnJob: Job? = null
    private var roundStarterToggle: Int = 0

    init {
        transport.refreshBluetoothState()
        observeTransportEvents()
    }

    fun updatePlayerName(name: String) {
        val clean = name.take(18)
        _core.update { it.copy(playerName = clean) }
        if (_core.value.role == DuelSessionRole.BLUETOOTH_HOST &&
            _core.value.screen == MinesweeperScreenRoute.HOST_LOBBY
        ) {
            rebuildAndBroadcastLobby()
        }
    }

    fun updateBoardSize(size: DuelBoardSize) {
        _core.update { it.copy(selectedSize = size) }
        if (_core.value.role == DuelSessionRole.BLUETOOTH_HOST &&
            _core.value.screen == MinesweeperScreenRoute.HOST_LOBBY
        ) {
            rebuildAndBroadcastLobby()
        }
    }

    fun toggleRulesSheet(show: Boolean) {
        _core.update { it.copy(showRulesSheet = show) }
    }

    fun dismissToast() {
        _core.update { it.copy(toastMessage = null) }
    }

    fun onPermissionsResult() {
        transport.refreshBluetoothState()
        val defaultNames = setOf("Player", "Player 1", "Oyuncu", "Oyuncu 1", "Spieler", "Spieler 1", "Joueur", "Joueur 1", "Jugador", "Jugador 1", "玩家", "玩家 1")
        if (_core.value.playerName in defaultNames) {
            val hwName = transport.getLocalDeviceName()
            if (hwName !in defaultNames) {
                _core.update { it.copy(playerName = hwName.take(16)) }
            }
        }
    }

    // --- Navigation & Mode Launchers ---

    fun startSoloMode() {
        botTurnJob?.cancel()
        transport.stopAll()
        _core.update {
            it.copy(
                screen = MinesweeperScreenRoute.SOLO_GAME,
                role = DuelSessionRole.NONE,
                duelView = null
            )
        }
    }

    fun startPassAndPlayDuel() {
        botTurnJob?.cancel()
        transport.stopAll()
        val defaultP1 = trText("Player 1", "Oyuncu 1", "Spieler 1", "Joueur 1", "Jugador 1", "玩家 1")
        val defaultP2 = trText("Player 2", "Oyuncu 2", "Spieler 2", "Joueur 2", "Jugador 2", "玩家 2")
        val p1 = _core.value.playerName.trim().ifBlank { defaultP1 }
        val seats = listOf(
            DuelLobbySeat(0, p1, DuelSeatType.LOCAL_HUMAN),
            DuelLobbySeat(1, defaultP2, DuelSeatType.LOCAL_HUMAN)
        )
        roundStarterToggle = 0
        duelEngine.startNewMatch(
            size = _core.value.selectedSize,
            matchSeats = seats,
            passAndPlay = true,
            startingSeat = 0
        )
        _core.update {
            it.copy(
                screen = MinesweeperScreenRoute.DUEL_GAME,
                role = DuelSessionRole.PASS_AND_PLAY,
                lobbySeats = seats,
                assignedSeat = 0,
                duelView = duelEngine.buildViewForSeat(0)
            )
        }
    }

    fun openHostLobby() {
        botTurnJob?.cancel()
        connectedClientAddress = null
        connectedClientName = null
        transport.refreshBluetoothState()
        transport.startHostServer(maxClients = 1)
        _core.update {
            it.copy(
                screen = MinesweeperScreenRoute.HOST_LOBBY,
                role = DuelSessionRole.BLUETOOTH_HOST,
                assignedSeat = 0,
                duelView = null
            )
        }
        rebuildAndBroadcastLobby()
    }

    fun openJoinLobby() {
        botTurnJob?.cancel()
        connectedClientAddress = null
        connectedClientName = null
        transport.stopAll()
        transport.refreshBluetoothState()
        _core.update {
            it.copy(
                screen = MinesweeperScreenRoute.JOIN_LOBBY,
                role = DuelSessionRole.BLUETOOTH_CLIENT,
                isConnectingClient = false,
                connectedHostName = null,
                duelView = null
            )
        }
        transport.startDiscoveryScan()
    }

    fun rescanNearbyPhones() {
        transport.startDiscoveryScan()
    }

    fun connectToHostDevice(device: DiscoveredBluetoothDevice) {
        _core.update { it.copy(isConnectingClient = true) }
        transport.connectToHost(device.address)
    }

    fun startHostedDuelMatch() {
        if (_core.value.role != DuelSessionRole.BLUETOOTH_HOST) return
        val seats = buildHostLobbySeats()
        roundStarterToggle = 0
        duelEngine.startNewMatch(
            size = _core.value.selectedSize,
            matchSeats = seats,
            passAndPlay = false,
            startingSeat = 0
        )
        _core.update {
            it.copy(
                screen = MinesweeperScreenRoute.DUEL_GAME,
                lobbySeats = seats,
                assignedSeat = 0,
                duelView = duelEngine.buildViewForSeat(0)
            )
        }
        broadcastDuelStates()
        scheduleBotIfNeeded()
    }

    fun onDuelCellTapped(row: Int, col: Int) {
        val state = _core.value
        val view = state.duelView ?: return
        if (view.winnerSeat != null) return

        when (state.role) {
            DuelSessionRole.PASS_AND_PLAY -> {
                val activeSeat = duelEngine.currentTurnSeat
                if (duelEngine.tapCell(activeSeat, row, col)) {
                    _core.update { it.copy(duelView = duelEngine.buildViewForSeat(0)) }
                }
            }

            DuelSessionRole.BLUETOOTH_HOST -> {
                if (duelEngine.currentTurnSeat != 0) return
                if (duelEngine.tapCell(0, row, col)) {
                    broadcastDuelStates()
                    scheduleBotIfNeeded()
                }
            }

            DuelSessionRole.BLUETOOTH_CLIENT -> {
                if (view.currentTurnSeat != view.mySeatIndex) return
                transport.sendToHost(WirePacket.TapCellRequest(row = row, col = col))
            }

            DuelSessionRole.NONE -> Unit
        }
    }

    fun playAgainDuelRematch() {
        val state = _core.value
        if (state.role == DuelSessionRole.BLUETOOTH_CLIENT) return
        botTurnJob?.cancel()
        roundStarterToggle = 1 - roundStarterToggle
        duelEngine.startNewMatch(
            size = state.selectedSize,
            matchSeats = duelEngine.seats,
            passAndPlay = state.role == DuelSessionRole.PASS_AND_PLAY,
            startingSeat = roundStarterToggle
        )
        if (state.role == DuelSessionRole.BLUETOOTH_HOST) {
            broadcastDuelStates()
            scheduleBotIfNeeded()
        } else {
            _core.update { it.copy(duelView = duelEngine.buildViewForSeat(0)) }
        }
    }

    fun leaveToHome() {
        botTurnJob?.cancel()
        if (_core.value.role == DuelSessionRole.BLUETOOTH_HOST) {
            transport.broadcastToAllClients(
                WirePacket.DisconnectNotice(
                    trText(
                        "Host closed the board.",
                        "Kurucu tahtayı kapattı.",
                        "Host hat das Spielfeld geschlossen.",
                        "L'hôte a fermé la grille.",
                        "El anfitrión cerró el tablero.",
                        "房主已关闭棋盘。"
                    )
                )
            )
        }
        transport.stopAll()
        connectedClientAddress = null
        connectedClientName = null
        _core.update {
            it.copy(
                screen = MinesweeperScreenRoute.HOME,
                role = DuelSessionRole.NONE,
                isConnectingClient = false,
                connectedHostName = null,
                duelView = null
            )
        }
    }

    private fun buildHostLobbySeats(): List<DuelLobbySeat> {
        val hostName = _core.value.playerName.trim().ifBlank {
            trText("Host", "Kurucu", "Host", "Hôte", "Anfitrión", "房主")
        }
        val clientAddr = connectedClientAddress
        val clientName = connectedClientName
        val seat2 = if (clientAddr != null && clientName != null) {
            DuelLobbySeat(1, clientName, DuelSeatType.BLUETOOTH_HUMAN)
        } else {
            DuelLobbySeat(
                1,
                trText("Tactical AI", "Taktik YZ", "Taktik-KI", "IA Tactique", "IA Táctica", "战术 AI"),
                DuelSeatType.BOT
            )
        }
        return listOf(
            DuelLobbySeat(0, hostName, DuelSeatType.HOST_HUMAN),
            seat2
        )
    }

    private fun rebuildAndBroadcastLobby() {
        val seats = buildHostLobbySeats()
        _core.update { it.copy(lobbySeats = seats) }
        val addr = connectedClientAddress ?: return
        transport.sendToClient(
            addr,
            WirePacket.LobbyUpdate(
                hostName = seats[0].name,
                assignedSeat = 1,
                boardSize = _core.value.selectedSize,
                seats = seats
            )
        )
    }

    private fun broadcastDuelStates() {
        _core.update { it.copy(duelView = duelEngine.buildViewForSeat(0)) }
        val addr = connectedClientAddress ?: return
        transport.sendToClient(addr, WirePacket.GameStateUpdate(duelEngine.buildViewForSeat(1)))
    }

    private fun scheduleBotIfNeeded() {
        botTurnJob?.cancel()
        if (_core.value.role != DuelSessionRole.BLUETOOTH_HOST) return
        if (duelEngine.winnerSeat != null) return
        val activeSeat = duelEngine.currentTurnSeat
        val seatInfo = duelEngine.seats.getOrNull(activeSeat) ?: return
        if (seatInfo.seatType != DuelSeatType.BOT) return

        botTurnJob = viewModelScope.launch {
            while (duelEngine.winnerSeat == null &&
                duelEngine.seats.getOrNull(duelEngine.currentTurnSeat)?.seatType == DuelSeatType.BOT
            ) {
                delay(650L)
                val pick = duelEngine.chooseSmartBotMove() ?: break
                duelEngine.tapCell(duelEngine.currentTurnSeat, pick.first, pick.second)
                broadcastDuelStates()
            }
        }
    }

    private fun observeTransportEvents() {
        viewModelScope.launch {
            transport.events.collect { event ->
                when (event) {
                    is BluetoothTransportManager.TransportEvent.ClientSocketConnected -> {
                        connectedClientAddress = event.address
                        connectedClientName = event.deviceName
                        rebuildAndBroadcastLobby()
                    }

                    is BluetoothTransportManager.TransportEvent.PacketFromClient -> {
                        when (val pkt = event.packet) {
                            is WirePacket.JoinHello -> {
                                connectedClientAddress = event.address
                                connectedClientName = pkt.playerName.trim().ifBlank {
                                    trText("Player 2", "Oyuncu 2", "Spieler 2", "Joueur 2", "Jugador 2", "玩家 2")
                                }
                                if (_core.value.screen == MinesweeperScreenRoute.DUEL_GAME) {
                                    broadcastDuelStates()
                                } else {
                                    rebuildAndBroadcastLobby()
                                }
                            }

                            is WirePacket.TapCellRequest -> {
                                if (_core.value.screen == MinesweeperScreenRoute.DUEL_GAME &&
                                    duelEngine.currentTurnSeat == 1
                                ) {
                                    if (duelEngine.tapCell(1, pkt.row, pkt.col)) {
                                        broadcastDuelStates()
                                        scheduleBotIfNeeded()
                                    }
                                }
                            }

                            else -> Unit
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.ClientDisconnected -> {
                        if (event.address == connectedClientAddress) {
                            connectedClientAddress = null
                            connectedClientName = null
                            if (_core.value.screen == MinesweeperScreenRoute.DUEL_GAME) {
                                duelEngine.replaceSeatWithBot(1)
                                _core.update {
                                    it.copy(
                                        toastMessage = trText(
                                            "Friend disconnected — AI took over Seat 2",
                                            "Arkadaş ayrıldı — 2. Koltuğu YZ devraldı",
                                            "Freund getrennt — KI übernimmt Platz 2",
                                            "Ami déconnecté — l'IA reprend le Siège 2",
                                            "Amigo desconectado — la IA tomó el Asiento 2",
                                            "好友已断开连接 — AI 接管了座位 2"
                                        )
                                    )
                                }
                                broadcastDuelStates()
                                scheduleBotIfNeeded()
                            } else if (_core.value.screen == MinesweeperScreenRoute.HOST_LOBBY) {
                                rebuildAndBroadcastLobby()
                            }
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.ConnectedToHost -> {
                        val myName = _core.value.playerName.trim().ifBlank {
                            trText("Player 2", "Oyuncu 2", "Spieler 2", "Joueur 2", "Jugador 2", "玩家 2")
                        }
                        transport.sendToHost(WirePacket.JoinHello(playerName = myName))
                    }

                    is BluetoothTransportManager.TransportEvent.PacketFromHost -> {
                        when (val pkt = event.packet) {
                            is WirePacket.LobbyUpdate -> {
                                _core.update {
                                    it.copy(
                                        isConnectingClient = false,
                                        connectedHostName = pkt.hostName,
                                        assignedSeat = pkt.assignedSeat,
                                        selectedSize = pkt.boardSize,
                                        lobbySeats = pkt.seats
                                    )
                                }
                            }

                            is WirePacket.GameStateUpdate -> {
                                _core.update {
                                    it.copy(
                                        isConnectingClient = false,
                                        screen = MinesweeperScreenRoute.DUEL_GAME,
                                        duelView = pkt.view
                                    )
                                }
                            }

                            is WirePacket.JoinRejected -> {
                                _core.update {
                                    it.copy(
                                        isConnectingClient = false,
                                        toastMessage = pkt.reason
                                    )
                                }
                                leaveToHome()
                            }

                            is WirePacket.DisconnectNotice -> {
                                _core.update { it.copy(toastMessage = pkt.reason) }
                                leaveToHome()
                            }

                            is WirePacket.BackToLobby -> {
                                _core.update {
                                    it.copy(
                                        screen = MinesweeperScreenRoute.JOIN_LOBBY,
                                        duelView = null
                                    )
                                }
                            }

                            else -> Unit
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.DisconnectedFromHost -> {
                        if (_core.value.role == DuelSessionRole.BLUETOOTH_CLIENT) {
                            _core.update { it.copy(toastMessage = event.reason) }
                            leaveToHome()
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.TransportError -> {
                        _core.update {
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

    override fun onCleared() {
        super.onCleared()
        transport.release()
    }
}

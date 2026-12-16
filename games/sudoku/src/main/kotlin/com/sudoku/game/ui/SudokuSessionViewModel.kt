package com.sudoku.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.airplanemodegames.i18n.trText
import com.sudoku.game.bluetooth.BluetoothTransportManager
import com.sudoku.game.bluetooth.DiscoveredBluetoothDevice
import com.sudoku.game.bluetooth.WirePacket
import com.sudoku.game.engine.SoloSudokuEngine
import com.sudoku.game.engine.SudokuDuelEngine
import com.sudoku.game.model.DuelLobbySeat
import com.sudoku.game.model.DuelSeatType
import com.sudoku.game.model.SoloSudokuState
import com.sudoku.game.model.SudokuDifficulty
import com.sudoku.game.model.SudokuDuelView
import com.sudoku.game.model.defaultSudokuBotName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SudokuScreenRoute {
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

data class SudokuSessionState(
    val screen: SudokuScreenRoute = SudokuScreenRoute.HOME,
    val role: DuelSessionRole = DuelSessionRole.NONE,
    val playerName: String = BluetoothTransportManager.defaultPlayer1Name(),
    val difficulty: SudokuDifficulty = SudokuDifficulty.MEDIUM,
    val showRulesSheet: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val isScanningDevices: Boolean = false,
    val isConnectingClient: Boolean = false,
    val connectedHostName: String? = null,
    val assignedSeat: Int = 0,
    val discoveredDevices: List<DiscoveredBluetoothDevice> = emptyList(),
    val lobbySeats: List<DuelLobbySeat> = emptyList(),
    val soloState: SoloSudokuState? = null,
    val duelView: SudokuDuelView? = null,
    val duelSelectedRow: Int? = null,
    val duelSelectedCol: Int? = null,
    val toastMessage: String? = null
)

class SudokuSessionViewModel(application: Application) : AndroidViewModel(application) {

    val transport = BluetoothTransportManager(application.applicationContext)
    private val soloEngine = SoloSudokuEngine()
    private val duelEngine = SudokuDuelEngine()

    private val _core = MutableStateFlow(
        SudokuSessionState(
            playerName = transport.getLocalDeviceName().take(16)
        )
    )

    val uiState: StateFlow<SudokuSessionState> = combine(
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
    private var soloTimerJob: Job? = null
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
            _core.value.screen == SudokuScreenRoute.HOST_LOBBY
        ) {
            rebuildAndBroadcastLobby()
        }
    }

    fun updateDifficulty(diff: SudokuDifficulty) {
        _core.update { it.copy(difficulty = diff) }
        if (_core.value.role == DuelSessionRole.BLUETOOTH_HOST &&
            _core.value.screen == SudokuScreenRoute.HOST_LOBBY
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
        if (BluetoothTransportManager.isDefaultPlayerName(_core.value.playerName)) {
            val hwName = transport.getLocalDeviceName()
            if (!BluetoothTransportManager.isDefaultPlayerName(hwName)) {
                _core.update { it.copy(playerName = hwName.take(16)) }
            }
        }
    }

    // --- Solo Sudoku Actions ---

    fun startSoloMatch(diff: SudokuDifficulty = _core.value.difficulty) {
        botTurnJob?.cancel()
        soloTimerJob?.cancel()
        transport.stopAll()
        viewModelScope.launch {
            val generatedState = withContext(Dispatchers.Default) {
                soloEngine.createNewGame(diff)
            }
            _core.update {
                it.copy(
                    difficulty = diff,
                    screen = SudokuScreenRoute.SOLO_GAME,
                    role = DuelSessionRole.NONE,
                    soloState = generatedState,
                    duelView = null
                )
            }
            startSoloTimer()
        }
    }

    fun onSoloCellTap(row: Int, col: Int) {
        val solo = _core.value.soloState ?: return
        _core.update { it.copy(soloState = soloEngine.selectCell(solo, row, col)) }
    }

    fun onSoloDigitInput(digit: Int) {
        val solo = _core.value.soloState ?: return
        val next = soloEngine.inputDigit(solo, digit)
        _core.update { it.copy(soloState = next) }
        if (next.isCompleted) soloTimerJob?.cancel()
    }

    fun onSoloToggleNotes() {
        val solo = _core.value.soloState ?: return
        _core.update { it.copy(soloState = soloEngine.toggleNotesMode(solo)) }
    }

    fun onSoloErase() {
        val solo = _core.value.soloState ?: return
        _core.update { it.copy(soloState = soloEngine.eraseSelected(solo)) }
    }

    fun onSoloUndo() {
        val solo = _core.value.soloState ?: return
        _core.update { it.copy(soloState = soloEngine.undo(solo)) }
    }

    fun onSoloHint() {
        val solo = _core.value.soloState ?: return
        val next = soloEngine.applyHint(solo)
        _core.update { it.copy(soloState = next) }
        if (next.isCompleted) soloTimerJob?.cancel()
    }

    fun addSoloHints(extra: Int = 3) {
        _core.update { state ->
            val solo = state.soloState ?: return@update state
            state.copy(soloState = solo.copy(hintsRemaining = solo.hintsRemaining + extra))
        }
    }

    private fun startSoloTimer() {
        soloTimerJob?.cancel()
        soloTimerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                _core.update { state ->
                    val solo = state.soloState
                    if (solo != null && !solo.isCompleted && state.screen == SudokuScreenRoute.SOLO_GAME) {
                        state.copy(soloState = solo.copy(elapsedSeconds = (solo.elapsedSeconds + 1).coerceAtMost(9999)))
                    } else {
                        state
                    }
                }
            }
        }
    }

    // --- 2-Player Duel Modes (Pass & Play + Bluetooth + AI) ---

    fun startPassAndPlayDuel() {
        botTurnJob?.cancel()
        soloTimerJob?.cancel()
        transport.stopAll()
        val p1 = _core.value.playerName.trim().ifBlank { BluetoothTransportManager.defaultPlayer1Name() }
        val seats = listOf(
            DuelLobbySeat(0, p1, DuelSeatType.LOCAL_HUMAN),
            DuelLobbySeat(1, BluetoothTransportManager.defaultPlayer2Name(), DuelSeatType.LOCAL_HUMAN)
        )
        val diff = _core.value.difficulty
        roundStarterToggle = 0
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                duelEngine.startNewMatch(diff, seats, passAndPlay = true, startingSeat = 0)
            }
            _core.update {
                it.copy(
                    screen = SudokuScreenRoute.DUEL_GAME,
                    role = DuelSessionRole.PASS_AND_PLAY,
                    lobbySeats = seats,
                    assignedSeat = 0,
                    duelSelectedRow = null,
                    duelSelectedCol = null,
                    duelView = duelEngine.buildViewForSeat(0)
                )
            }
        }
    }

    fun openHostLobby() {
        botTurnJob?.cancel()
        soloTimerJob?.cancel()
        connectedClientAddress = null
        connectedClientName = null
        transport.refreshBluetoothState()
        transport.startHostServer(maxClients = 1)
        _core.update {
            it.copy(
                screen = SudokuScreenRoute.HOST_LOBBY,
                role = DuelSessionRole.BLUETOOTH_HOST,
                assignedSeat = 0,
                duelView = null
            )
        }
        rebuildAndBroadcastLobby()
    }

    fun openJoinLobby() {
        botTurnJob?.cancel()
        soloTimerJob?.cancel()
        connectedClientAddress = null
        connectedClientName = null
        transport.stopAll()
        transport.refreshBluetoothState()
        _core.update {
            it.copy(
                screen = SudokuScreenRoute.JOIN_LOBBY,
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
        val diff = _core.value.difficulty
        roundStarterToggle = 0
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                duelEngine.startNewMatch(diff, seats, passAndPlay = false, startingSeat = 0)
            }
            _core.update {
                it.copy(
                    screen = SudokuScreenRoute.DUEL_GAME,
                    lobbySeats = seats,
                    assignedSeat = 0,
                    duelSelectedRow = null,
                    duelSelectedCol = null
                )
            }
            broadcastDuelStates()
            scheduleBotIfNeeded()
        }
    }

    fun onDuelCellSelect(row: Int, col: Int) {
        _core.update { it.copy(duelSelectedRow = row, duelSelectedCol = col) }
    }

    fun onDuelDigitInput(digit: Int) {
        val state = _core.value
        val view = state.duelView ?: return
        if (view.winnerSeat != null) return
        val r = state.duelSelectedRow ?: return
        val c = state.duelSelectedCol ?: return
        if (view.board[r][c].value != 0) return

        when (state.role) {
            DuelSessionRole.PASS_AND_PLAY -> {
                val activeSeat = duelEngine.currentTurnSeat
                if (duelEngine.placeDigit(activeSeat, r, c, digit)) {
                    _core.update { it.copy(duelView = duelEngine.buildViewForSeat(0)) }
                }
            }

            DuelSessionRole.BLUETOOTH_HOST -> {
                if (duelEngine.currentTurnSeat != 0) return
                if (duelEngine.placeDigit(0, r, c, digit)) {
                    broadcastDuelStates()
                    scheduleBotIfNeeded()
                }
            }

            DuelSessionRole.BLUETOOTH_CLIENT -> {
                if (view.currentTurnSeat != view.mySeatIndex) return
                transport.sendToHost(WirePacket.PlaceDigitRequest(row = r, col = c, digit = digit))
            }

            DuelSessionRole.NONE -> Unit
        }
    }

    fun playAgainDuelRematch() {
        val state = _core.value
        if (state.role == DuelSessionRole.BLUETOOTH_CLIENT) return
        botTurnJob?.cancel()
        roundStarterToggle = 1 - roundStarterToggle
        val diff = state.difficulty
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                duelEngine.startNewMatch(
                    diff = diff,
                    matchSeats = duelEngine.seats,
                    passAndPlay = state.role == DuelSessionRole.PASS_AND_PLAY,
                    startingSeat = roundStarterToggle
                )
            }
            _core.update { it.copy(duelSelectedRow = null, duelSelectedCol = null) }
            if (state.role == DuelSessionRole.BLUETOOTH_HOST) {
                broadcastDuelStates()
                scheduleBotIfNeeded()
            } else {
                _core.update { it.copy(duelView = duelEngine.buildViewForSeat(0)) }
            }
        }
    }

    fun leaveToHome() {
        botTurnJob?.cancel()
        soloTimerJob?.cancel()
        if (_core.value.role == DuelSessionRole.BLUETOOTH_HOST) {
            transport.broadcastToAllClients(
                WirePacket.DisconnectNotice(
                    trText(
                        "Host closed the board.",
                        "Kurucu tahtayı kapattı.",
                        "Der Host hat das Spiel beendet.",
                        "L'hôte a fermé la grille.",
                        "El anfitrión cerró el tablero.",
                        "房主关闭了棋盘。"
                    )
                )
            )
        }
        transport.stopAll()
        connectedClientAddress = null
        connectedClientName = null
        _core.update {
            it.copy(
                screen = SudokuScreenRoute.HOME,
                role = DuelSessionRole.NONE,
                isConnectingClient = false,
                connectedHostName = null,
                soloState = null,
                duelView = null,
                duelSelectedRow = null,
                duelSelectedCol = null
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
            DuelLobbySeat(1, defaultSudokuBotName(), DuelSeatType.BOT)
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
                difficulty = _core.value.difficulty,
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
                delay(700L)
                val pick = duelEngine.chooseSmartBotMove() ?: break
                duelEngine.placeDigit(duelEngine.currentTurnSeat, pick.first, pick.second, pick.third)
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
                                    BluetoothTransportManager.defaultPlayer2Name()
                                }
                                if (_core.value.screen == SudokuScreenRoute.DUEL_GAME) {
                                    broadcastDuelStates()
                                } else {
                                    rebuildAndBroadcastLobby()
                                }
                            }

                            is WirePacket.PlaceDigitRequest -> {
                                if (_core.value.screen == SudokuScreenRoute.DUEL_GAME &&
                                    duelEngine.currentTurnSeat == 1
                                ) {
                                    if (duelEngine.placeDigit(1, pkt.row, pkt.col, pkt.digit)) {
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
                            if (_core.value.screen == SudokuScreenRoute.DUEL_GAME) {
                                duelEngine.replaceSeatWithBot(1)
                                _core.update {
                                    it.copy(
                                        toastMessage = trText(
                                            "Friend disconnected — AI took over Seat 2",
                                            "Arkadaşının bağlantısı kesildi — 2. koltuğu YZ devraldı",
                                            "Verbindung getrennt — KI übernimmt Platz 2",
                                            "Ami déconnecté — l'IA reprend la place 2",
                                            "Amigo desconectado — la IA tomó el asiento 2",
                                            "好友已断开连接 — AI 接管了座位 2"
                                        )
                                    )
                                }
                                broadcastDuelStates()
                                scheduleBotIfNeeded()
                            } else if (_core.value.screen == SudokuScreenRoute.HOST_LOBBY) {
                                rebuildAndBroadcastLobby()
                            }
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.ConnectedToHost -> {
                        val myName = _core.value.playerName.trim().ifBlank {
                            BluetoothTransportManager.defaultPlayer2Name()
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
                                        difficulty = pkt.difficulty,
                                        lobbySeats = pkt.seats
                                    )
                                }
                            }

                            is WirePacket.GameStateUpdate -> {
                                _core.update {
                                    it.copy(
                                        isConnectingClient = false,
                                        screen = SudokuScreenRoute.DUEL_GAME,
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
                                        screen = SudokuScreenRoute.JOIN_LOBBY,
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

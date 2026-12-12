package com.battleship.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.airplanemodegames.i18n.trText
import com.battleship.game.bluetooth.BluetoothTransportManager
import com.battleship.game.bluetooth.DiscoveredBluetoothDevice
import com.battleship.game.bluetooth.WirePacket
import com.battleship.game.engine.BattleshipEngine
import com.battleship.game.engine.FleetPlacementHelper
import com.battleship.game.model.BattleshipGameView
import com.battleship.game.model.MatchPhase
import com.battleship.game.model.NavalGridPreset
import com.battleship.game.model.NavalLobbySeat
import com.battleship.game.model.NavalSeatType
import com.battleship.game.model.PlacedShip
import com.battleship.game.model.defaultNavalBotName
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NavalScreenRoute {
    HOME,
    HOST_LOBBY,
    JOIN_LOBBY,
    NAVAL_MATCH
}

enum class NavalSessionRole {
    NONE,
    SOLO_VS_AI,
    PASS_AND_PLAY,
    BLUETOOTH_HOST,
    BLUETOOTH_CLIENT
}

data class BattleshipSessionState(
    val screen: NavalScreenRoute = NavalScreenRoute.HOME,
    val role: NavalSessionRole = NavalSessionRole.NONE,
    val playerName: String = BluetoothTransportManager.defaultCommanderName(),
    val preset: NavalGridPreset = NavalGridPreset.CLASSIC_10,
    val showRulesSheet: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val isScanningDevices: Boolean = false,
    val isConnectingClient: Boolean = false,
    val connectedHostName: String? = null,
    val assignedSeat: Int = 0,
    val discoveredDevices: List<DiscoveredBluetoothDevice> = emptyList(),
    val lobbySeats: List<NavalLobbySeat> = emptyList(),
    // Fleet Setup Draft
    val activeSetupSeat: Int = 0,
    val draftShips: List<PlacedShip> = emptyList(),
    val selectedShipId: Int? = 0,
    val waitingForOpponentSetup: Boolean = false,
    // Pass & Play Privacy Curtain
    val passAndPlayCurtainSeat: Int? = null,
    val gameView: BattleshipGameView? = null,
    val toastMessage: String? = null
)

class BattleshipSessionViewModel(application: Application) : AndroidViewModel(application) {

    val transport = BluetoothTransportManager(application.applicationContext)
    private val engine = BattleshipEngine()

    private val _core = MutableStateFlow(
        BattleshipSessionState(
            playerName = transport.getLocalDeviceName().take(16)
        )
    )

    val uiState: StateFlow<BattleshipSessionState> = combine(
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
        if (_core.value.role == NavalSessionRole.BLUETOOTH_HOST &&
            _core.value.screen == NavalScreenRoute.HOST_LOBBY
        ) {
            rebuildAndBroadcastLobby()
        }
    }

    fun updatePreset(preset: NavalGridPreset) {
        _core.update { it.copy(preset = preset) }
        if (_core.value.role == NavalSessionRole.BLUETOOTH_HOST &&
            _core.value.screen == NavalScreenRoute.HOST_LOBBY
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
        if (BluetoothTransportManager.isDefaultCommanderName(_core.value.playerName)) {
            val hwName = transport.getLocalDeviceName()
            if (!BluetoothTransportManager.isDefaultCommanderName(hwName)) {
                _core.update { it.copy(playerName = hwName.take(16)) }
            }
        }
    }

    // --- Mode Launchers ---

    fun startSoloMatch() {
        botTurnJob?.cancel()
        transport.stopAll()
        val p1 = _core.value.playerName.trim().ifBlank { BluetoothTransportManager.defaultCommanderName() }
        val seats = listOf(
            NavalLobbySeat(0, p1, NavalSeatType.HOST_HUMAN),
            NavalLobbySeat(1, defaultNavalBotName(), NavalSeatType.BOT)
        )
        roundStarterToggle = 0
        val preset = _core.value.preset
        engine.startSetup(preset, seats, passAndPlay = false, startingSeat = 0)
        val initialDraft = FleetPlacementHelper.generateRandomFleet(preset)
        _core.update {
            it.copy(
                screen = NavalScreenRoute.NAVAL_MATCH,
                role = NavalSessionRole.SOLO_VS_AI,
                lobbySeats = seats,
                assignedSeat = 0,
                activeSetupSeat = 0,
                draftShips = initialDraft,
                selectedShipId = initialDraft.firstOrNull()?.id,
                waitingForOpponentSetup = false,
                passAndPlayCurtainSeat = null,
                gameView = engine.buildViewForSeat(0)
            )
        }
    }

    fun startPassAndPlayMatch() {
        botTurnJob?.cancel()
        transport.stopAll()
        val p1 = _core.value.playerName.trim().ifBlank {
            trText("Player 1", "Oyuncu 1", "Spieler 1", "Joueur 1", "Jugador 1", "玩家 1")
        }
        val seats = listOf(
            NavalLobbySeat(0, p1, NavalSeatType.LOCAL_HUMAN),
            NavalLobbySeat(
                1,
                trText("Player 2", "Oyuncu 2", "Spieler 2", "Joueur 2", "Jugador 2", "玩家 2"),
                NavalSeatType.LOCAL_HUMAN
            )
        )
        roundStarterToggle = 0
        val preset = _core.value.preset
        engine.startSetup(preset, seats, passAndPlay = true, startingSeat = 0)
        val initialDraft = FleetPlacementHelper.generateRandomFleet(preset)
        _core.update {
            it.copy(
                screen = NavalScreenRoute.NAVAL_MATCH,
                role = NavalSessionRole.PASS_AND_PLAY,
                lobbySeats = seats,
                assignedSeat = 0,
                activeSetupSeat = 0,
                draftShips = initialDraft,
                selectedShipId = initialDraft.firstOrNull()?.id,
                waitingForOpponentSetup = false,
                passAndPlayCurtainSeat = null,
                gameView = engine.buildViewForSeat(0)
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
                screen = NavalScreenRoute.HOST_LOBBY,
                role = NavalSessionRole.BLUETOOTH_HOST,
                assignedSeat = 0,
                gameView = null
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
                screen = NavalScreenRoute.JOIN_LOBBY,
                role = NavalSessionRole.BLUETOOTH_CLIENT,
                isConnectingClient = false,
                connectedHostName = null,
                gameView = null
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

    fun startHostedBluetoothMatch() {
        if (_core.value.role != NavalSessionRole.BLUETOOTH_HOST) return
        val seats = buildHostLobbySeats()
        val preset = _core.value.preset
        roundStarterToggle = 0
        engine.startSetup(preset, seats, passAndPlay = false, startingSeat = 0)
        val hostDraft = FleetPlacementHelper.generateRandomFleet(preset)
        _core.update {
            it.copy(
                screen = NavalScreenRoute.NAVAL_MATCH,
                lobbySeats = seats,
                assignedSeat = 0,
                activeSetupSeat = 0,
                draftShips = hostDraft,
                selectedShipId = hostDraft.firstOrNull()?.id,
                waitingForOpponentSetup = false,
                passAndPlayCurtainSeat = null
            )
        }
        broadcastMatchStates()
    }

    // --- Fleet Setup Interactions ---

    fun shuffleDraftFleet() {
        val state = _core.value
        val fresh = FleetPlacementHelper.generateRandomFleet(state.preset)
        _core.update {
            it.copy(
                draftShips = fresh,
                selectedShipId = it.selectedShipId ?: fresh.firstOrNull()?.id
            )
        }
    }

    fun selectDraftShip(shipId: Int) {
        _core.update { it.copy(selectedShipId = shipId) }
    }

    fun rotateSelectedShip() {
        val state = _core.value
        val id = state.selectedShipId ?: return
        val rotated = FleetPlacementHelper.rotateShip(state.draftShips, state.preset.gridSize, id)
        if (rotated != null) {
            _core.update { it.copy(draftShips = rotated) }
        } else {
            _core.update {
                it.copy(
                    toastMessage = trText(
                        "Blocked by another ship — move it to open water first",
                        "Başka bir gemi engelliyor — önce açık suya taşıyın",
                        "Durch ein anderes Schiff blockiert — bewege es zuerst in freies Wasser",
                        "Bloqué par un autre navire — déplacez-le d'abord en eau libre",
                        "Bloqueado por otro barco — muévelo primero a aguas abiertas",
                        "被其他舰船阻挡 — 请先移至开阔水域"
                    )
                )
            }
        }
    }

    fun onSetupGridTap(row: Int, col: Int) {
        val state = _core.value
        val tappedShip = state.draftShips.find { s ->
            s.occupiedCells().any { (sr, sc) -> sr == row && sc == col }
        }
        if (tappedShip != null) {
            if (tappedShip.id == state.selectedShipId) {
                rotateSelectedShip()
            } else {
                _core.update { it.copy(selectedShipId = tappedShip.id) }
            }
            return
        }

        val selectedId = state.selectedShipId ?: return
        val moved = FleetPlacementHelper.moveShip(state.draftShips, state.preset.gridSize, selectedId, row, col)
        if (moved != null) {
            _core.update { it.copy(draftShips = moved) }
        }
    }

    fun lockInFleet() {
        val state = _core.value
        when (state.role) {
            NavalSessionRole.SOLO_VS_AI -> {
                if (engine.submitFleet(0, state.draftShips)) {
                    _core.update {
                        it.copy(
                            waitingForOpponentSetup = false,
                            gameView = engine.buildViewForSeat(0)
                        )
                    }
                    scheduleBotIfNeeded()
                }
            }

            NavalSessionRole.PASS_AND_PLAY -> {
                if (state.activeSetupSeat == 0) {
                    if (engine.submitFleet(0, state.draftShips)) {
                        val p2Draft = FleetPlacementHelper.generateRandomFleet(state.preset)
                        _core.update {
                            it.copy(
                                activeSetupSeat = 1,
                                draftShips = p2Draft,
                                selectedShipId = p2Draft.firstOrNull()?.id,
                                passAndPlayCurtainSeat = 1,
                                gameView = engine.buildViewForSeat(1)
                            )
                        }
                    }
                } else {
                    if (engine.submitFleet(1, state.draftShips)) {
                        val starter = engine.currentTurnSeat
                        _core.update {
                            it.copy(
                                passAndPlayCurtainSeat = starter,
                                gameView = engine.buildViewForSeat(starter)
                            )
                        }
                    }
                }
            }

            NavalSessionRole.BLUETOOTH_HOST -> {
                if (engine.submitFleet(0, state.draftShips)) {
                    val stillSetup = engine.phase == MatchPhase.FLEET_SETUP
                    _core.update { it.copy(waitingForOpponentSetup = stillSetup) }
                    broadcastMatchStates()
                    if (!stillSetup) scheduleBotIfNeeded()
                }
            }

            NavalSessionRole.BLUETOOTH_CLIENT -> {
                _core.update { it.copy(waitingForOpponentSetup = true) }
                transport.sendToHost(WirePacket.SubmitFleetRequest(state.draftShips))
            }

            NavalSessionRole.NONE -> Unit
        }
    }

    fun revealPassAndPlayCurtain() {
        _core.update { it.copy(passAndPlayCurtainSeat = null) }
    }

    // --- Battle Firing Interactions ---

    fun onEnemyRadarTapped(row: Int, col: Int) {
        val state = _core.value
        val view = state.gameView ?: return
        if (view.phase != MatchPhase.BATTLE || view.winnerSeat != null) return

        when (state.role) {
            NavalSessionRole.SOLO_VS_AI -> {
                if (engine.currentTurnSeat != 0) return
                if (engine.fireTorpedo(0, row, col)) {
                    _core.update { it.copy(gameView = engine.buildViewForSeat(0)) }
                    scheduleBotIfNeeded()
                }
            }

            NavalSessionRole.PASS_AND_PLAY -> {
                val shooter = engine.currentTurnSeat
                if (engine.fireTorpedo(shooter, row, col)) {
                    val nextTurn = engine.currentTurnSeat
                    val switched = engine.phase == MatchPhase.BATTLE && nextTurn != shooter
                    _core.update {
                        it.copy(
                            gameView = engine.buildViewForSeat(nextTurn),
                            passAndPlayCurtainSeat = if (switched) nextTurn else null
                        )
                    }
                }
            }

            NavalSessionRole.BLUETOOTH_HOST -> {
                if (engine.currentTurnSeat != 0) return
                if (engine.fireTorpedo(0, row, col)) {
                    broadcastMatchStates()
                    scheduleBotIfNeeded()
                }
            }

            NavalSessionRole.BLUETOOTH_CLIENT -> {
                if (view.currentTurnSeat != view.mySeatIndex) return
                transport.sendToHost(WirePacket.FireTorpedoRequest(row, col))
            }

            NavalSessionRole.NONE -> Unit
        }
    }

    fun playAgainRematch() {
        val state = _core.value
        if (state.role == NavalSessionRole.BLUETOOTH_CLIENT) return
        botTurnJob?.cancel()
        roundStarterToggle = 1 - roundStarterToggle
        val preset = state.preset
        engine.startSetup(
            gridPreset = preset,
            matchSeats = engine.seats,
            passAndPlay = state.role == NavalSessionRole.PASS_AND_PLAY,
            startingSeat = roundStarterToggle
        )
        val freshDraft = FleetPlacementHelper.generateRandomFleet(preset)
        _core.update {
            it.copy(
                activeSetupSeat = 0,
                draftShips = freshDraft,
                selectedShipId = freshDraft.firstOrNull()?.id,
                waitingForOpponentSetup = false,
                passAndPlayCurtainSeat = null
            )
        }
        if (state.role == NavalSessionRole.BLUETOOTH_HOST) {
            broadcastMatchStates()
        } else {
            _core.update { it.copy(gameView = engine.buildViewForSeat(0)) }
        }
    }

    fun leaveToHome() {
        botTurnJob?.cancel()
        if (_core.value.role == NavalSessionRole.BLUETOOTH_HOST) {
            transport.broadcastToAllClients(
                WirePacket.DisconnectNotice(
                    trText(
                        "Host closed the sea.",
                        "Kurucu denizi kapattı.",
                        "Der Host hat die See geschlossen.",
                        "L'hôte a fermé la mer.",
                        "El anfitrión cerró el mar.",
                        "房主关闭了海域。"
                    )
                )
            )
        }
        transport.stopAll()
        connectedClientAddress = null
        connectedClientName = null
        _core.update {
            it.copy(
                screen = NavalScreenRoute.HOME,
                role = NavalSessionRole.NONE,
                isConnectingClient = false,
                connectedHostName = null,
                waitingForOpponentSetup = false,
                passAndPlayCurtainSeat = null,
                gameView = null
            )
        }
    }

    private fun buildHostLobbySeats(): List<NavalLobbySeat> {
        val hostName = _core.value.playerName.trim().ifBlank {
            trText("Host", "Kurucu", "Host", "Hôte", "Anfitrión", "房主")
        }
        val clientAddr = connectedClientAddress
        val clientName = connectedClientName
        val seat2 = if (clientAddr != null && clientName != null) {
            NavalLobbySeat(1, clientName, NavalSeatType.BLUETOOTH_HUMAN)
        } else {
            NavalLobbySeat(1, defaultNavalBotName(), NavalSeatType.BOT)
        }
        return listOf(
            NavalLobbySeat(0, hostName, NavalSeatType.HOST_HUMAN),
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
                preset = _core.value.preset,
                seats = seats
            )
        )
    }

    private fun broadcastMatchStates() {
        _core.update { it.copy(gameView = engine.buildViewForSeat(0)) }
        val addr = connectedClientAddress ?: return
        transport.sendToClient(addr, WirePacket.GameStateUpdate(engine.buildViewForSeat(1)))
    }

    private fun scheduleBotIfNeeded() {
        botTurnJob?.cancel()
        val role = _core.value.role
        if (role != NavalSessionRole.SOLO_VS_AI && role != NavalSessionRole.BLUETOOTH_HOST) return
        if (engine.phase != MatchPhase.BATTLE || engine.winnerSeat != null) return
        val activeSeat = engine.currentTurnSeat
        val seatInfo = engine.seats.getOrNull(activeSeat) ?: return
        if (seatInfo.seatType != NavalSeatType.BOT) return

        botTurnJob = viewModelScope.launch {
            while (engine.phase == MatchPhase.BATTLE &&
                engine.winnerSeat == null &&
                engine.seats.getOrNull(engine.currentTurnSeat)?.seatType == NavalSeatType.BOT
            ) {
                delay(650L)
                val shooter = engine.currentTurnSeat
                val shot = engine.chooseSmartBotShot(shooter) ?: break
                engine.fireTorpedo(shooter, shot.first, shot.second)
                if (role == NavalSessionRole.BLUETOOTH_HOST) {
                    broadcastMatchStates()
                } else {
                    _core.update { it.copy(gameView = engine.buildViewForSeat(0)) }
                }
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
                                    BluetoothTransportManager.defaultCommander2Name()
                                }
                                if (_core.value.screen == NavalScreenRoute.NAVAL_MATCH) {
                                    broadcastMatchStates()
                                } else {
                                    rebuildAndBroadcastLobby()
                                }
                            }

                            is WirePacket.SubmitFleetRequest -> {
                                if (_core.value.screen == NavalScreenRoute.NAVAL_MATCH &&
                                    engine.phase == MatchPhase.FLEET_SETUP
                                ) {
                                    if (engine.submitFleet(1, pkt.ships)) {
                                        if (engine.phase == MatchPhase.BATTLE) {
                                            _core.update { it.copy(waitingForOpponentSetup = false) }
                                        }
                                        broadcastMatchStates()
                                        scheduleBotIfNeeded()
                                    }
                                }
                            }

                            is WirePacket.FireTorpedoRequest -> {
                                if (_core.value.screen == NavalScreenRoute.NAVAL_MATCH &&
                                    engine.phase == MatchPhase.BATTLE &&
                                    engine.currentTurnSeat == 1
                                ) {
                                    if (engine.fireTorpedo(1, pkt.row, pkt.col)) {
                                        broadcastMatchStates()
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
                            if (_core.value.screen == NavalScreenRoute.NAVAL_MATCH) {
                                engine.replaceSeatWithBot(1)
                                _core.update {
                                    it.copy(
                                        waitingForOpponentSetup = false,
                                        toastMessage = trText(
                                            "Friend disconnected — Naval AI took over",
                                            "Arkadaşının bağlantısı kesildi — Deniz YZ devraldı",
                                            "Verbindung getrennt — Marine-KI übernimmt",
                                            "Ami déconnecté — l'IA Navale prend le relais",
                                            "Amigo desconectado — la IA Naval tomó el mando",
                                            "好友已断开连接 — 海战 AI 已接管"
                                        )
                                    )
                                }
                                broadcastMatchStates()
                                scheduleBotIfNeeded()
                            } else if (_core.value.screen == NavalScreenRoute.HOST_LOBBY) {
                                rebuildAndBroadcastLobby()
                            }
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.ConnectedToHost -> {
                        val myName = _core.value.playerName.trim().ifBlank {
                            BluetoothTransportManager.defaultCommander2Name()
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
                                        preset = pkt.preset,
                                        lobbySeats = pkt.seats
                                    )
                                }
                            }

                            is WirePacket.GameStateUpdate -> {
                                val incomingView = pkt.view
                                val wasInMatch = _core.value.screen == NavalScreenRoute.NAVAL_MATCH
                                val enteringNewSetup = incomingView.phase == MatchPhase.FLEET_SETUP &&
                                    (!wasInMatch || _core.value.gameView?.phase == MatchPhase.GAME_OVER)
                                val clientDraft = if (enteringNewSetup) {
                                    FleetPlacementHelper.generateRandomFleet(incomingView.preset)
                                } else {
                                    _core.value.draftShips
                                }

                                _core.update {
                                    it.copy(
                                        isConnectingClient = false,
                                        screen = NavalScreenRoute.NAVAL_MATCH,
                                        preset = incomingView.preset,
                                        draftShips = clientDraft,
                                        selectedShipId = if (enteringNewSetup) clientDraft.firstOrNull()?.id else it.selectedShipId,
                                        waitingForOpponentSetup = if (incomingView.phase != MatchPhase.FLEET_SETUP) false else it.waitingForOpponentSetup,
                                        gameView = incomingView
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
                                        screen = NavalScreenRoute.JOIN_LOBBY,
                                        gameView = null
                                    )
                                }
                            }

                            else -> Unit
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.DisconnectedFromHost -> {
                        if (_core.value.role == NavalSessionRole.BLUETOOTH_CLIENT) {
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

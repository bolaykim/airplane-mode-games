package com.tavla.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.airplanemodegames.i18n.trText
import com.tavla.game.bluetooth.BluetoothTransportManager
import com.tavla.game.bluetooth.ClientActionDto
import com.tavla.game.bluetooth.DiscoveredBluetoothDevice
import com.tavla.game.bluetooth.WirePacket
import com.tavla.game.bot.TavlaBot
import com.tavla.game.engine.TavlaEngine
import com.tavla.game.engine.TavlaMoveGenerator
import com.tavla.game.model.BAR_POINT
import com.tavla.game.model.BEAR_OFF_POINT
import com.tavla.game.model.CheckerColor
import com.tavla.game.model.CheckerStep
import com.tavla.game.model.LobbySeat
import com.tavla.game.model.PlayerGameView
import com.tavla.game.model.SeatType
import com.tavla.game.model.TurnPhase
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

data class ConnectedOpponent(
    val address: String,
    val name: String
)

data class SessionUiState(
    val screen: AppScreen = AppScreen.HOME,
    val role: SessionRole = SessionRole.NONE,
    val playerName: String = "",
    val secondPlayerName: String = "",
    val targetMatchScore: Int = 5,
    val lobbySeats: List<LobbySeat> = emptyList(),
    val assignedSeat: Int = 0,
    val isConnectingClient: Boolean = false,
    val connectedHostName: String? = null,
    val gameView: PlayerGameView? = null,
    val selectedPoint: Int? = null,
    val toastMessage: String? = null,
    val showRulesSheet: Boolean = false,
    val bluetoothSupported: Boolean = true,
    val bluetoothEnabled: Boolean = false,
    val isScanningDevices: Boolean = false,
    val discoveredDevices: List<DiscoveredBluetoothDevice> = emptyList()
)

class GameSessionViewModel(application: Application) : AndroidViewModel(application) {

    val transport = BluetoothTransportManager(application.applicationContext)

    private val engine = TavlaEngine()
    private val botAi = TavlaBot()

    private var connectedOpponent: ConnectedOpponent? = null
    private var botTurnJob: Job? = null
    private var matchCounter: Int = 0
    private var lastTappedSourcePoint: Int? = null
    private var lastTapTimestampMs: Long = 0L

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

    fun updateTargetMatchScore(points: Int) {
        val valid = points.coerceIn(1, 7)
        _coreState.update { it.copy(targetMatchScore = valid) }
        if (_coreState.value.role == SessionRole.BLUETOOTH_HOST && _coreState.value.screen == AppScreen.HOST_LOBBY) {
            rebuildAndBroadcastLobby()
        }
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

    // =========================================================================
    // 1. SOLO MODE (1 Human vs Smart Tavla Bot — instant offline match)
    // =========================================================================

    fun startSoloQuickMatch() {
        transport.stopAll()
        connectedOpponent = null
        val seats = listOf(
            LobbySeat(0, effectivePlayerName(), CheckerColor.WHITE, SeatType.HOST_HUMAN),
            LobbySeat(1, TavlaBot.localizedBotName(0), CheckerColor.BLACK, SeatType.BOT)
        )
        _coreState.update {
            it.copy(
                role = SessionRole.SOLO_HOST,
                assignedSeat = 0,
                lobbySeats = seats,
                selectedPoint = null
            )
        }
        launchAuthoritativeMatch(seats, passAndPlay = false)
    }

    // =========================================================================
    // 2. PASS & PLAY (2 Human Players sharing 1 Phone Tray Table)
    // =========================================================================

    fun startPassAndPlayMatch() {
        transport.stopAll()
        connectedOpponent = null
        val p1 = effectivePlayerName()
        val p2 = effectiveSecondPlayerName()
        val seats = listOf(
            LobbySeat(0, p1, CheckerColor.WHITE, SeatType.HOST_HUMAN),
            LobbySeat(1, p2, CheckerColor.BLACK, SeatType.LOCAL_HUMAN)
        )
        _coreState.update {
            it.copy(
                role = SessionRole.PASS_AND_PLAY,
                assignedSeat = 0,
                lobbySeats = seats,
                selectedPoint = null
            )
        }
        launchAuthoritativeMatch(seats, passAndPlay = true)
    }

    // =========================================================================
    // 3. HOST BLUETOOTH BOARD (1 Host White + 1 Bluetooth Friend Black / Bot)
    // =========================================================================

    fun openHostLobby() {
        transport.refreshBluetoothState()
        if (!transport.hasAllRequiredPermissions()) {
            showToast(
                trText(
                    "Grant Bluetooth permissions first to host a board.",
                    "Tahta kurmak için önce Bluetooth izinlerini verin.",
                    "Erteile zuerst Bluetooth-Berechtigungen, um ein Brett zu erstellen.",
                    "Accordez d'abord les autorisations Bluetooth pour héberger un plateau.",
                    "Concede primero los permisos de Bluetooth para crear un tablero.",
                    "请先授予蓝牙权限以创建棋盘。"
                )
            )
            return
        }
        if (!transport.isBluetoothEnabled.value) {
            showToast(
                trText(
                    "Turn ON Bluetooth first (Airplane Mode can stay ON!).",
                    "Önce Bluetooth'u açın (Uçak Modu açık kalabilir!).",
                    "Schalte zuerst Bluetooth EIN (Flugmodus kann an bleiben!).",
                    "Activez d'abord le Bluetooth (le mode Avion peut rester activé !).",
                    "Activa primero el Bluetooth (¡el Modo Avión puede seguir activo!).",
                    "请先开启蓝牙（飞行模式可保持开启！）。"
                )
            )
            return
        }

        connectedOpponent = null
        transport.startHostServer(maxClients = 1)
        val seats = buildBluetoothSeats(hostName = effectivePlayerName(), opponent = null)
        _coreState.update {
            it.copy(
                screen = AppScreen.HOST_LOBBY,
                role = SessionRole.BLUETOOTH_HOST,
                assignedSeat = 0,
                lobbySeats = seats,
                gameView = null,
                selectedPoint = null
            )
        }
    }

    fun startHostedMatch() {
        val state = _coreState.value
        if (state.role != SessionRole.BLUETOOTH_HOST) return
        val seats = buildBluetoothSeats(hostName = effectivePlayerName(), opponent = connectedOpponent)
        _coreState.update { it.copy(lobbySeats = seats, selectedPoint = null) }
        launchAuthoritativeMatch(seats, passAndPlay = false)
    }

    fun startNextRound() {
        val role = _coreState.value.role
        if (role == SessionRole.BLUETOOTH_CLIENT || role == SessionRole.NONE) return
        when (val res = engine.startNextRound()) {
            is TavlaEngine.ActionResult.Invalid -> showToast(res.reason)
            TavlaEngine.ActionResult.Success -> {
                _coreState.update { it.copy(selectedPoint = null) }
                syncAllViewsAndScheduleBot()
            }
        }
    }

    fun playAgainNewMatch() {
        val state = _coreState.value
        val seats = when (state.role) {
            SessionRole.SOLO_HOST -> listOf(
                LobbySeat(0, effectivePlayerName(), CheckerColor.WHITE, SeatType.HOST_HUMAN),
                LobbySeat(1, TavlaBot.localizedBotName(matchCounter), CheckerColor.BLACK, SeatType.BOT)
            )

            SessionRole.PASS_AND_PLAY -> listOf(
                LobbySeat(0, effectivePlayerName(), CheckerColor.WHITE, SeatType.HOST_HUMAN),
                LobbySeat(1, effectiveSecondPlayerName(), CheckerColor.BLACK, SeatType.LOCAL_HUMAN)
            )

            SessionRole.BLUETOOTH_HOST -> buildBluetoothSeats(
                hostName = effectivePlayerName(),
                opponent = connectedOpponent
            )

            else -> return
        }
        _coreState.update { it.copy(lobbySeats = seats, selectedPoint = null) }
        launchAuthoritativeMatch(seats, passAndPlay = (state.role == SessionRole.PASS_AND_PLAY))
    }

    // =========================================================================
    // 4. JOIN BLUETOOTH BOARD (Client Mode — Seat 1 / Black)
    // =========================================================================

    fun openJoinLobby() {
        transport.refreshBluetoothState()
        if (!transport.hasAllRequiredPermissions()) {
            showToast(
                trText(
                    "Grant Bluetooth permissions first to find nearby boards.",
                    "Yakındaki tahtaları bulmak için önce Bluetooth izinlerini verin.",
                    "Erteile zuerst Bluetooth-Berechtigungen, um Bretter in der Nähe zu finden.",
                    "Accordez d'abord les autorisations Bluetooth pour chercher des plateaux.",
                    "Concede primero los permisos de Bluetooth para buscar tableros cercanos.",
                    "请先授予蓝牙权限以查找附近棋盘。"
                )
            )
            return
        }
        if (!transport.isBluetoothEnabled.value) {
            showToast(
                trText(
                    "Turn ON Bluetooth first (Airplane Mode can stay ON!).",
                    "Önce Bluetooth'u açın (Uçak Modu açık kalabilir!).",
                    "Schalte zuerst Bluetooth EIN (Flugmodus kann an bleiben!).",
                    "Activez d'abord le Bluetooth (le mode Avion peut rester activé !).",
                    "Activa primero el Bluetooth (¡el Modo Avión puede seguir activo!).",
                    "请先开启蓝牙（飞行模式可保持开启！）。"
                )
            )
            return
        }

        transport.loadBondedDevices()
        transport.startDiscoveryScan()
        _coreState.update {
            it.copy(
                screen = AppScreen.JOIN_LOBBY,
                role = SessionRole.BLUETOOTH_CLIENT,
                isConnectingClient = false,
                connectedHostName = null,
                lobbySeats = emptyList(),
                gameView = null,
                selectedPoint = null
            )
        }
    }

    fun rescanNearbyPhones() {
        transport.startDiscoveryScan()
    }

    fun connectToHostDevice(device: DiscoveredBluetoothDevice) {
        _coreState.update {
            it.copy(
                isConnectingClient = true,
                connectedHostName = null,
                toastMessage = trText(
                    "Connecting to ${device.name}…",
                    "${device.name} cihazına bağlanıyor…",
                    "Verbinde mit ${device.name}…",
                    "Connexion à ${device.name}…",
                    "Conectando con ${device.name}…",
                    "正在连接 ${device.name}…"
                )
            )
        }
        transport.connectToHost(device.address)
    }

    fun leaveBoardAndReturnHome() {
        botTurnJob?.cancel()
        if (_coreState.value.role == SessionRole.BLUETOOTH_HOST) {
            transport.broadcastToAllClients(
                WirePacket.DisconnectNotice(
                    trText(
                        "Host closed the Tavla board.",
                        "Masa sahibi Tavla tahtasını kapattı.",
                        "Der Host hat das Tavla-Brett geschlossen.",
                        "L'hôte a fermé le plateau de Tavla.",
                        "El anfitrión cerró el tablero de Tavla.",
                        "房主已关闭双陆棋盘。"
                    )
                )
            )
        }
        connectedOpponent = null
        transport.stopAll()
        _coreState.update {
            it.copy(
                screen = AppScreen.HOME,
                role = SessionRole.NONE,
                lobbySeats = emptyList(),
                isConnectingClient = false,
                connectedHostName = null,
                gameView = null,
                selectedPoint = null
            )
        }
    }

    // =========================================================================
    // 5. BOARD GAMEPLAY INTERACTIONS (Host, Client, Solo, and Pass & Play!)
    // =========================================================================

    fun onRollDiceTapped() {
        val view = _coreState.value.gameView ?: return
        if (!canControlCurrentTurn(view)) {
            showToast(
                trText(
                    "Wait for your turn!",
                    "Sıranızı bekleyin!",
                    "Warte auf deinen Zug!",
                    "Attendez votre tour !",
                    "¡Espera tu turno!",
                    "请等待你的回合！"
                )
            )
            return
        }
        dispatchAction(ClientActionDto.RollDice)
    }

    fun onPassBlockedTurnTapped() {
        val view = _coreState.value.gameView ?: return
        if (!canControlCurrentTurn(view)) return
        dispatchAction(ClientActionDto.PassBlockedTurn)
    }

    fun onUndoStepTapped() {
        val view = _coreState.value.gameView ?: return
        if (!canControlCurrentTurn(view)) return
        dispatchAction(ClientActionDto.UndoStep)
    }

    /**
     * Plays the best/highest single-die move from the currently selected point (or from the Bar / first movable point).
     */
    fun onQuickMoveTapped() {
        val state = _coreState.value
        val view = state.gameView ?: return
        if (!canControlCurrentTurn(view) || view.phase != TurnPhase.MOVING) return

        val source = state.selectedPoint
            ?.takeIf { sel -> view.legalSteps.any { it.fromPoint == sel } }
            ?: view.legalSteps.firstOrNull()?.fromPoint
            ?: return

        val quickStep = TavlaMoveGenerator.chooseQuickMoveStep(view, source) ?: return
        lastTappedSourcePoint = null
        lastTapTimestampMs = 0L
        _coreState.update { it.copy(selectedPoint = null) }
        dispatchSingleOrChainSteps(listOf(quickStep))
    }

    fun onBoardLocationTapped(location: Int) {
        onBoardLocationTappedAt(location, System.currentTimeMillis())
    }

    /**
     * Handles tapping any point (1..24), Bar (0), or Bear-Off tray (25).
     *
     * Supports:
     * - Single-tap source -> Single-tap any 1-die OR combined multi-die destination (e.g. 5+3 or 4+4+4)
     * - Double-tap (fast second tap within 450ms) on any movable source point or Bar -> Instant Quick Move!
     */
    fun onBoardLocationTappedAt(location: Int, currentTimeMs: Long) {
        val state = _coreState.value
        val view = state.gameView ?: return
        if (!canControlCurrentTurn(view)) {
            if (!view.isPassAndPlay && view.currentTurnSeat != view.mySeatIndex) {
                showToast(
                    trText(
                        "Wait for your opponent's turn!",
                        "Rakibinizin hamlesini bekleyin!",
                        "Warte auf den Zug deines Gegners!",
                        "Attendez le tour de votre adversaire !",
                        "¡Espera el turno de tu rival!",
                        "请等待对手行动！"
                    )
                )
            }
            return
        }
        if (view.phase == TurnPhase.WAITING_FOR_ROLL) {
            showToast(
                trText(
                    "Tap 'Roll' first!",
                    "Önce 'Zar At' düğmesine dokunun!",
                    "Tippe zuerst auf ‚Würfeln‘!",
                    "Appuyez d'abord sur « Lancer » !",
                    "¡Pulsa «Tirar» primero!",
                    "请先点击“掷骰”！"
                )
            )
            return
        }
        if (view.phase != TurnPhase.MOVING) return

        val currentSelected = state.selectedPoint

        // 0. Check for Double-Tap Quick Move on the same movable source point (or Bar) within 450ms
        val isFastSecondTapOnSource = (location == lastTappedSourcePoint) &&
            (currentTimeMs - lastTapTimestampMs <= DOUBLE_TAP_WINDOW_MS) &&
            (location != BEAR_OFF_POINT) &&
            view.legalSteps.any { it.fromPoint == location }

        if (isFastSecondTapOnSource) {
            val quickStep = TavlaMoveGenerator.chooseQuickMoveStep(view, location)
            if (quickStep != null) {
                lastTappedSourcePoint = null
                lastTapTimestampMs = 0L
                _coreState.update { it.copy(selectedPoint = null) }
                dispatchSingleOrChainSteps(listOf(quickStep))
                return
            }
        }

        // 1. If a checker source is currently selected and `location` is a legal single-die OR compound multi-die destination -> Move!
        if (currentSelected != null && location != currentSelected) {
            val compoundMatch = view.compoundMoves.firstOrNull {
                it.fromPoint == currentSelected && it.toPoint == location
            }
            if (compoundMatch != null && compoundMatch.steps.isNotEmpty()) {
                lastTappedSourcePoint = null
                lastTapTimestampMs = 0L
                _coreState.update { it.copy(selectedPoint = null) }
                dispatchSingleOrChainSteps(compoundMatch.steps)
                return
            }

            val singleMatch = view.legalSteps.firstOrNull {
                it.fromPoint == currentSelected && it.toPoint == location
            }
            if (singleMatch != null) {
                lastTappedSourcePoint = null
                lastTapTimestampMs = 0L
                _coreState.update { it.copy(selectedPoint = null) }
                dispatchSingleOrChainSteps(listOf(singleMatch))
                return
            }
        }

        // 2. Slow second tap on the currently selected source deselects it (unless forced on Bar)
        if (currentSelected == location) {
            if (location == BAR_POINT) {
                // Record timestamp so a fast second tap on the auto-selected Bar triggers Quick Move!
                lastTappedSourcePoint = BAR_POINT
                lastTapTimestampMs = currentTimeMs
            } else {
                lastTappedSourcePoint = null
                lastTapTimestampMs = 0L
                _coreState.update { it.copy(selectedPoint = null) }
            }
            return
        }

        // 3. Otherwise, if `location` (Bar or Point 1..24) has legal moves -> Select it!
        if (location != BEAR_OFF_POINT && view.legalSteps.any { it.fromPoint == location }) {
            lastTappedSourcePoint = location
            lastTapTimestampMs = currentTimeMs
            _coreState.update { it.copy(selectedPoint = location) }
            return
        }

        // 4. Helpful feedback if player has a checker on the Bar
        val activePlayer = view.players.getOrNull(view.currentTurnSeat)
        if ((activePlayer?.barCount ?: 0) > 0) {
            lastTappedSourcePoint = BAR_POINT
            lastTapTimestampMs = currentTimeMs
            _coreState.update { it.copy(selectedPoint = BAR_POINT) }
            showToast(
                trText(
                    "Enter your hit checker from the center Bar first!",
                    "Önce ortadaki kırık pulunuzu oyuna sokun!",
                    "Bringe zuerst deinen geschlagenen Stein von der Bar ins Spiel!",
                    "Rentrez d'abord votre pion battu depuis la barre centrale !",
                    "¡Primero mete tu ficha capturada desde la barra central!",
                    "请先将中央栏上的被击中棋子重新入场！"
                )
            )
        }
    }

    private fun dispatchSingleOrChainSteps(steps: List<CheckerStep>) {
        if (steps.isEmpty()) return
        if (steps.size == 1) {
            val s = steps.first()
            dispatchAction(
                ClientActionDto.MoveChecker(
                    fromPoint = s.fromPoint,
                    toPoint = s.toPoint,
                    dieUsed = s.dieUsed
                )
            )
        } else {
            dispatchAction(ClientActionDto.MoveCheckerChain(steps = steps))
        }
    }

    private fun canControlCurrentTurn(view: PlayerGameView): Boolean {
        if (view.phase == TurnPhase.ROUND_OVER || view.phase == TurnPhase.MATCH_OVER) return false
        return if (view.isPassAndPlay) {
            true
        } else {
            view.currentTurnSeat == view.mySeatIndex
        }
    }

    private fun computeAutoSelection(view: PlayerGameView): Int? {
        if (!canControlCurrentTurn(view) || view.phase != TurnPhase.MOVING) return null
        // Auto-select Bar whenever the active player must enter from the Bar!
        if (view.legalSteps.any { it.fromPoint == BAR_POINT }) {
            return BAR_POINT
        }
        val prev = _coreState.value.selectedPoint
        return if (prev != null && view.legalSteps.any { it.fromPoint == prev }) prev else null
    }

    // =========================================================================
    // AUTHORITATIVE COORDINATOR & BOT TURN SCHEDULER
    // =========================================================================

    private fun dispatchAction(action: ClientActionDto) {
        val state = _coreState.value
        when (state.role) {
            SessionRole.SOLO_HOST, SessionRole.BLUETOOTH_HOST -> {
                handleAuthoritativeAction(seatIndex = 0, action = action, originAddress = null)
            }

            SessionRole.PASS_AND_PLAY -> {
                val activeSeat = engine.currentTurnSeat
                handleAuthoritativeAction(seatIndex = activeSeat, action = action, originAddress = null)
            }

            SessionRole.BLUETOOTH_CLIENT -> {
                transport.sendToHost(WirePacket.ActionRequest(action))
            }

            SessionRole.NONE -> Unit
        }
    }

    private fun launchAuthoritativeMatch(seats: List<LobbySeat>, passAndPlay: Boolean) {
        botTurnJob?.cancel()
        val openerSeat = matchCounter.mod(2)
        matchCounter++

        engine.startNewMatch(
            lobbySeats = seats,
            targetMatchScore = _coreState.value.targetMatchScore,
            startingSeat = openerSeat,
            passAndPlay = passAndPlay
        )

        _coreState.update {
            it.copy(
                screen = AppScreen.GAME_BOARD,
                selectedPoint = null
            )
        }
        syncAllViewsAndScheduleBot()
    }

    private fun handleAuthoritativeAction(
        seatIndex: Int,
        action: ClientActionDto,
        originAddress: String?
    ) {
        val result = when (action) {
            ClientActionDto.RollDice -> engine.rollDice(seatIndex)
            is ClientActionDto.MoveChecker -> engine.applyStep(
                seatIndex = seatIndex,
                fromPoint = action.fromPoint,
                toPoint = action.toPoint,
                dieUsed = action.dieUsed
            )

            is ClientActionDto.MoveCheckerChain -> engine.applyStepChain(
                seatIndex = seatIndex,
                steps = action.steps
            )

            ClientActionDto.UndoStep -> engine.undoLastStep(seatIndex)
            ClientActionDto.PassBlockedTurn -> engine.passBlockedTurn(seatIndex)
        }

        when (result) {
            is TavlaEngine.ActionResult.Invalid -> {
                if (originAddress != null) {
                    transport.sendToClient(originAddress, WirePacket.ActionError(result.reason))
                } else {
                    showToast(result.reason)
                }
            }

            TavlaEngine.ActionResult.Success -> {
                syncAllViewsAndScheduleBot()
            }
        }
    }

    private fun syncAllViewsAndScheduleBot() {
        val hostView = engine.buildViewForSeat(0)
        _coreState.update {
            it.copy(
                gameView = hostView,
                selectedPoint = computeAutoSelection(hostView)
            )
        }

        if (_coreState.value.role == SessionRole.BLUETOOTH_HOST) {
            connectedOpponent?.let { opp ->
                val clientView = engine.buildViewForSeat(1)
                transport.sendToClient(opp.address, WirePacket.GameStateUpdate(clientView))
            }
        }

        scheduleBotTurnsIfNeeded()
    }

    private fun scheduleBotTurnsIfNeeded() {
        botTurnJob?.cancel()
        if (engine.isRoundOrMatchOver) return
        val activeSeat = engine.getSeats().getOrNull(engine.currentTurnSeat) ?: return
        if (!activeSeat.isBot) return

        botTurnJob = viewModelScope.launch {
            while (!engine.isRoundOrMatchOver) {
                val botSeatIdx = engine.currentTurnSeat
                val seatObj = engine.getSeats().getOrNull(botSeatIdx) ?: break
                if (!seatObj.isBot) break

                val pauseMs = when (engine.phase) {
                    TurnPhase.WAITING_FOR_ROLL -> 650L
                    TurnPhase.MOVING -> 750L
                    TurnPhase.BLOCKED_NO_MOVES -> 1150L
                    else -> break
                }
                delay(pauseMs)

                if (engine.isRoundOrMatchOver || engine.currentTurnSeat != botSeatIdx) break

                when (val decision = botAi.chooseNextAction(engine, botSeatIdx)) {
                    TavlaBot.BotDecision.RollDice -> engine.rollDice(botSeatIdx)
                    is TavlaBot.BotDecision.PlayStep -> engine.applyStep(
                        seatIndex = botSeatIdx,
                        fromPoint = decision.step.fromPoint,
                        toPoint = decision.step.toPoint,
                        dieUsed = decision.step.dieUsed
                    )

                    TavlaBot.BotDecision.PassBlocked -> engine.passBlockedTurn(botSeatIdx)
                    null -> break
                }

                val hostView = engine.buildViewForSeat(0)
                _coreState.update {
                    it.copy(
                        gameView = hostView,
                        selectedPoint = computeAutoSelection(hostView)
                    )
                }
                if (_coreState.value.role == SessionRole.BLUETOOTH_HOST) {
                    connectedOpponent?.let { opp ->
                        val clientView = engine.buildViewForSeat(1)
                        transport.sendToClient(opp.address, WirePacket.GameStateUpdate(clientView))
                    }
                }
            }
        }
    }

    // =========================================================================
    // BLUETOOTH TRANSPORT EVENT HANDLING
    // =========================================================================

    private fun observeTransportEvents() {
        viewModelScope.launch {
            transport.events.collect { event ->
                when (event) {
                    is BluetoothTransportManager.TransportEvent.ClientSocketConnected -> {
                        if (_coreState.value.screen != AppScreen.HOST_LOBBY) {
                            transport.sendToClient(
                                event.address,
                                WirePacket.JoinRejected(
                                    trText(
                                        "A Tavla match is already underway on this board!",
                                        "Bu tahtada zaten devam eden bir Tavla maçı var!",
                                        "Auf diesem Brett läuft bereits ein Tavla-Match!",
                                        "Une partie de Tavla est déjà en cours sur ce plateau !",
                                        "¡Ya hay una partida de Tavla en curso en este tablero!",
                                        "该棋盘正在进行对局！"
                                    )
                                )
                            )
                        }
                    }

                    is BluetoothTransportManager.TransportEvent.PacketFromClient -> {
                        handlePacketFromClient(event.address, event.packet)
                    }

                    is BluetoothTransportManager.TransportEvent.ClientDisconnected -> {
                        handleClientDisconnect(event.address)
                    }

                    BluetoothTransportManager.TransportEvent.ConnectedToHost -> {
                        _coreState.update { it.copy(isConnectingClient = false) }
                        transport.sendToHost(WirePacket.JoinHello(playerName = effectivePlayerName()))
                    }

                    is BluetoothTransportManager.TransportEvent.PacketFromHost -> {
                        handlePacketFromHost(event.packet)
                    }

                    is BluetoothTransportManager.TransportEvent.DisconnectedFromHost -> {
                        if (_coreState.value.role == SessionRole.BLUETOOTH_CLIENT) {
                            _coreState.update {
                                it.copy(
                                    screen = AppScreen.HOME,
                                    role = SessionRole.NONE,
                                    isConnectingClient = false,
                                    connectedHostName = null,
                                    lobbySeats = emptyList(),
                                    gameView = null,
                                    selectedPoint = null,
                                    toastMessage = event.reason
                                )
                            }
                        }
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
        if (_coreState.value.role != SessionRole.BLUETOOTH_HOST) return

        when (packet) {
            is WirePacket.JoinHello -> {
                if (_coreState.value.screen != AppScreen.HOST_LOBBY) {
                    transport.sendToClient(
                        address,
                        WirePacket.JoinRejected(
                            trText(
                                "Match already started!",
                                "Maç zaten başladı!",
                                "Spiel hat bereits begonnen!",
                                "La partie a déjà commencé !",
                                "¡La partida ya ha comenzado!",
                                "对局已经开始！"
                            )
                        )
                    )
                    return
                }
                val current = connectedOpponent
                if (current != null && current.address != address) {
                    transport.sendToClient(
                        address,
                        WirePacket.JoinRejected(
                            trText(
                                "Both Tavla seats are full!",
                                "Tavla tahtasındaki her iki koltuk da dolu!",
                                "Beide Tavla-Plätze sind bereits besetzt!",
                                "Les deux places de Tavla sont occupées !",
                                "¡Ambos asientos de Tavla están ocupados!",
                                "双陆棋两个座位均已满！"
                            )
                        )
                    )
                    return
                }
                val cleanName = packet.playerName.trim().ifBlank {
                    trText("Friend", "Arkadaş", "Freund", "Ami", "Amigo", "好友")
                }
                connectedOpponent = ConnectedOpponent(address = address, name = cleanName)
                val blackLabel = CheckerColor.BLACK.localizedLabel
                showToast(
                    trText(
                        "✈️ $cleanName joined as $blackLabel!",
                        "✈️ $cleanName $blackLabel olarak katıldı!",
                        "✈️ $cleanName ist als $blackLabel beigetreten!",
                        "✈️ $cleanName a rejoint en tant que $blackLabel !",
                        "¡✈️ $cleanName se unió como $blackLabel!",
                        "✈️ $cleanName 已作为 ${blackLabel} 加入！"
                    )
                )
                rebuildAndBroadcastLobby()
            }

            is WirePacket.ActionRequest -> {
                val opp = connectedOpponent ?: return
                if (opp.address == address && _coreState.value.screen == AppScreen.GAME_BOARD) {
                    handleAuthoritativeAction(
                        seatIndex = 1,
                        action = packet.action,
                        originAddress = address
                    )
                }
            }

            else -> Unit
        }
    }

    private fun handleClientDisconnect(address: String) {
        if (_coreState.value.role != SessionRole.BLUETOOTH_HOST) return
        val opp = connectedOpponent ?: return
        if (opp.address != address) return
        connectedOpponent = null

        if (_coreState.value.screen == AppScreen.HOST_LOBBY) {
            showToast(
                trText(
                    "${opp.name} left the lobby.",
                    "${opp.name} lobiden ayrıldı.",
                    "${opp.name} hat die Lobby verlassen.",
                    "${opp.name} a quitté le salon.",
                    "${opp.name} salió de la sala.",
                    "${opp.name} 已离开大厅。"
                )
            )
            rebuildAndBroadcastLobby()
        } else if (_coreState.value.screen == AppScreen.GAME_BOARD) {
            val takeoverNote = engine.convertDisconnectedPlayerToBot(address)
            if (takeoverNote != null) {
                showToast(takeoverNote)
                syncAllViewsAndScheduleBot()
            }
        }
    }

    private fun handlePacketFromHost(packet: WirePacket) {
        when (packet) {
            is WirePacket.JoinRejected -> {
                transport.stopAll()
                _coreState.update {
                    it.copy(
                        isConnectingClient = false,
                        connectedHostName = null,
                        toastMessage = packet.reason
                    )
                }
            }

            is WirePacket.LobbyUpdate -> {
                _coreState.update {
                    it.copy(
                        screen = AppScreen.JOIN_LOBBY,
                        isConnectingClient = false,
                        connectedHostName = packet.hostName,
                        assignedSeat = packet.assignedSeat,
                        targetMatchScore = packet.targetScore,
                        lobbySeats = packet.seats,
                        gameView = null
                    )
                }
            }

            is WirePacket.GameStateUpdate -> {
                _coreState.update {
                    it.copy(
                        screen = AppScreen.GAME_BOARD,
                        assignedSeat = packet.view.mySeatIndex,
                        gameView = packet.view,
                        selectedPoint = computeAutoSelection(packet.view)
                    )
                }
            }

            is WirePacket.ActionError -> {
                showToast(packet.message)
            }

            WirePacket.BackToLobby -> {
                _coreState.update {
                    it.copy(
                        screen = AppScreen.JOIN_LOBBY,
                        gameView = null,
                        selectedPoint = null
                    )
                }
            }

            is WirePacket.DisconnectNotice -> {
                transport.stopAll()
                _coreState.update {
                    it.copy(
                        screen = AppScreen.HOME,
                        role = SessionRole.NONE,
                        lobbySeats = emptyList(),
                        connectedHostName = null,
                        gameView = null,
                        selectedPoint = null,
                        toastMessage = packet.reason
                    )
                }
            }

            else -> Unit
        }
    }

    private fun rebuildAndBroadcastLobby() {
        val hostName = effectivePlayerName()
        val targetPts = _coreState.value.targetMatchScore
        val seats = buildBluetoothSeats(hostName = hostName, opponent = connectedOpponent)
        _coreState.update { it.copy(lobbySeats = seats) }
        connectedOpponent?.let { opp ->
            transport.sendToClient(
                opp.address,
                WirePacket.LobbyUpdate(
                    hostName = hostName,
                    assignedSeat = 1,
                    targetScore = targetPts,
                    seats = seats
                )
            )
        }
    }

    private fun buildBluetoothSeats(
        hostName: String,
        opponent: ConnectedOpponent?
    ): List<LobbySeat> {
        val seat0 = LobbySeat(
            seatIndex = 0,
            name = hostName,
            color = CheckerColor.WHITE,
            seatType = SeatType.HOST_HUMAN,
            isConnected = true
        )
        val seat1 = if (opponent != null) {
            LobbySeat(
                seatIndex = 1,
                name = opponent.name,
                color = CheckerColor.BLACK,
                seatType = SeatType.BLUETOOTH_HUMAN,
                clientAddress = opponent.address,
                isConnected = true
            )
        } else {
            LobbySeat(
                seatIndex = 1,
                name = TavlaBot.localizedBotName(0),
                color = CheckerColor.BLACK,
                seatType = SeatType.BOT,
                isConnected = true
            )
        }
        return listOf(seat0, seat1)
    }

    private fun effectivePlayerName(): String {
        return _coreState.value.playerName.trim().ifBlank {
            BluetoothTransportManager.defaultPassengerName()
        }
    }

    private fun effectiveSecondPlayerName(): String {
        return _coreState.value.secondPlayerName.trim().ifBlank {
            trText("Player 2", "Oyuncu 2", "Spieler 2", "Joueur 2", "Jugador 2", "玩家 2")
        }
    }

    private fun showToast(msg: String) {
        _coreState.update { it.copy(toastMessage = msg) }
    }

    override fun onCleared() {
        super.onCleared()
        transport.release()
    }

    companion object {
        const val DOUBLE_TAP_WINDOW_MS = 450L
    }
}

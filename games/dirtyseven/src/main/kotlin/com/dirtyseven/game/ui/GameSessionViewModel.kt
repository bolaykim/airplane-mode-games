package com.dirtyseven.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.airplanemodegames.i18n.trText
import com.dirtyseven.game.bluetooth.BluetoothTransportManager
import com.dirtyseven.game.bluetooth.ClientActionDto
import com.dirtyseven.game.bluetooth.DiscoveredBluetoothDevice
import com.dirtyseven.game.bluetooth.WirePacket
import com.dirtyseven.game.bot.PisYediliBot
import com.dirtyseven.game.engine.PisYediliEngine
import com.dirtyseven.game.model.Card
import com.dirtyseven.game.model.LobbySeat
import com.dirtyseven.game.model.PlayerGameView
import com.dirtyseven.game.model.Rank
import com.dirtyseven.game.model.SeatType
import com.dirtyseven.game.model.Suit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    HOST_LOBBY,
    JOIN_LOBBY,
    GAME_TABLE
}

enum class SessionRole {
    NONE,
    SOLO_HOST,
    BLUETOOTH_HOST,
    BLUETOOTH_CLIENT
}

data class ConnectedPassenger(
    val address: String,
    val name: String,
    val seatIndex: Int
)

data class SessionUiState(
    val screen: AppScreen = AppScreen.HOME,
    val role: SessionRole = SessionRole.NONE,
    val playerName: String = "Player 1",
    val lobbySeats: List<LobbySeat> = emptyList(),
    val assignedSeat: Int = 0,
    val isConnectingClient: Boolean = false,
    val connectedHostName: String? = null,
    val gameView: PlayerGameView? = null,
    val pendingJackCard: Card? = null,
    val toastMessage: String? = null,
    val showRulesSheet: Boolean = false,
    val bluetoothSupported: Boolean = true,
    val bluetoothEnabled: Boolean = false,
    val isScanningDevices: Boolean = false,
    val discoveredDevices: List<DiscoveredBluetoothDevice> = emptyList()
)

class GameSessionViewModel(application: Application) : AndroidViewModel(application) {

    val transport = BluetoothTransportManager(application.applicationContext)

    private val engine = PisYediliEngine()
    private val botAi = PisYediliBot()

    private val connectedPassengers = mutableListOf<ConnectedPassenger>()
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

    fun toggleRulesSheet(show: Boolean) {
        _coreState.update { it.copy(showRulesSheet = show) }
    }

    fun dismissToast() {
        _coreState.update { it.copy(toastMessage = null) }
    }

    fun onPermissionsResult() {
        transport.refreshBluetoothState()
        if (_coreState.value.playerName in BluetoothTransportManager.DEFAULT_PASSENGER_NAMES) {
            _coreState.update { it.copy(playerName = transport.getLocalDeviceName().take(16)) }
        }
    }

    // =========================================================================
    // 1. SOLO MODE (1 Human + 3 Smart Bots — instant offline play)
    // =========================================================================

    fun startSoloQuickMatch() {
        transport.stopAll()
        connectedPassengers.clear()
        val myName = effectivePlayerName()
        val seats = buildFourSeats(hostName = myName, passengers = emptyList())
        _coreState.update {
            it.copy(
                role = SessionRole.SOLO_HOST,
                assignedSeat = 0,
                lobbySeats = seats,
                pendingJackCard = null
            )
        }
        launchAuthoritativeMatch(seats)
    }

    // =========================================================================
    // 2. HOST BLUETOOTH TABLE (1 Host + 1..3 Passengers + Remaining Bots to 4)
    // =========================================================================

    fun openHostLobby() {
        transport.refreshBluetoothState()
        if (!transport.hasAllRequiredPermissions()) {
            showToast(
                trText(
                    "Grant Bluetooth permissions first to host a plane table.",
                    "Masa kurmak için önce Bluetooth izinlerini verin.",
                    "Erteile zuerst Bluetooth-Berechtigungen, um einen Tisch zu erstellen.",
                    "Accordez d'abord les autorisations Bluetooth pour créer une table.",
                    "Concede primero permisos de Bluetooth para crear una mesa.",
                    "请先授予蓝牙权限以创建牌桌。"
                )
            )
            return
        }
        if (!transport.isBluetoothEnabled.value) {
            showToast(
                trText(
                    "Turn ON Bluetooth first (Airplane Mode can stay ON!).",
                    "Önce Bluetooth'u açın (Uçak Modu açık kalabilir!).",
                    "Schalte zuerst Bluetooth EIN (Flugmodus kann AN bleiben!).",
                    "Activez d'abord le Bluetooth (le mode Avion peut rester activé !).",
                    "Activa primero el Bluetooth (¡el modo Avión puede seguir activo!).",
                    "请先开启蓝牙（飞行模式可保持开启！）。"
                )
            )
            return
        }

        connectedPassengers.clear()
        transport.startHostServer(maxClients = 3)
        val seats = buildFourSeats(hostName = effectivePlayerName(), passengers = emptyList())
        _coreState.update {
            it.copy(
                screen = AppScreen.HOST_LOBBY,
                role = SessionRole.BLUETOOTH_HOST,
                assignedSeat = 0,
                lobbySeats = seats,
                gameView = null,
                pendingJackCard = null
            )
        }
    }

    fun startHostedMatch() {
        val state = _coreState.value
        if (state.role != SessionRole.BLUETOOTH_HOST) return
        val seats = buildFourSeats(hostName = effectivePlayerName(), passengers = connectedPassengers)
        _coreState.update { it.copy(lobbySeats = seats, pendingJackCard = null) }
        launchAuthoritativeMatch(seats)
    }

    fun playAgainRematch() {
        val state = _coreState.value
        if (state.role != SessionRole.SOLO_HOST && state.role != SessionRole.BLUETOOTH_HOST) return
        val seats = buildFourSeats(
            hostName = effectivePlayerName(),
            passengers = if (state.role == SessionRole.BLUETOOTH_HOST) connectedPassengers else emptyList()
        )
        _coreState.update { it.copy(lobbySeats = seats, pendingJackCard = null) }
        launchAuthoritativeMatch(seats)
    }

    // =========================================================================
    // 3. JOIN BLUETOOTH TABLE (Client Passenger Mode)
    // =========================================================================

    fun openJoinLobby() {
        transport.refreshBluetoothState()
        if (!transport.hasAllRequiredPermissions()) {
            showToast(
                trText(
                    "Grant Bluetooth permissions first to find nearby plane tables.",
                    "Yakındaki masaları bulmak için önce Bluetooth izinlerini verin.",
                    "Erteile zuerst Bluetooth-Berechtigungen, um Tische in der Nähe zu finden.",
                    "Accordez d'abord les autorisations Bluetooth pour trouver des tables proches.",
                    "Concede primero permisos de Bluetooth para buscar mesas cercanas.",
                    "请先授予蓝牙权限以搜索附近的牌桌。"
                )
            )
            return
        }
        if (!transport.isBluetoothEnabled.value) {
            showToast(
                trText(
                    "Turn ON Bluetooth first (Airplane Mode can stay ON!).",
                    "Önce Bluetooth'u açın (Uçak Modu açık kalabilir!).",
                    "Schalte zuerst Bluetooth EIN (Flugmodus kann AN bleiben!).",
                    "Activez d'abord le Bluetooth (le mode Avion peut rester activé !).",
                    "Activa primero el Bluetooth (¡el modo Avión puede seguir activo!).",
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
                pendingJackCard = null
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
                    "${device.name} cihazına bağlanılıyor…",
                    "Verbinde mit ${device.name}…",
                    "Connexion à ${device.name}…",
                    "Conectando con ${device.name}…",
                    "正在连接 ${device.name}…"
                )
            )
        }
        transport.connectToHost(device.address)
    }

    fun leaveTableAndReturnHome() {
        botTurnJob?.cancel()
        if (_coreState.value.role == SessionRole.BLUETOOTH_HOST) {
            transport.broadcastToAllClients(
                WirePacket.DisconnectNotice(
                    trText(
                        "Host closed the table.",
                        "Kurucu masayı kapattı.",
                        "Der Host hat den Tisch geschlossen.",
                        "L'hôte a fermé la table.",
                        "El anfitrión cerró la mesa.",
                        "房主已关闭牌桌。"
                    )
                )
            )
        }
        connectedPassengers.clear()
        transport.stopAll()
        _coreState.update {
            it.copy(
                screen = AppScreen.HOME,
                role = SessionRole.NONE,
                lobbySeats = emptyList(),
                isConnectingClient = false,
                connectedHostName = null,
                gameView = null,
                pendingJackCard = null
            )
        }
    }

    // =========================================================================
    // 4. PLAYER GAMEPLAY ACTIONS (Works identically for Host, Solo, and Client!)
    // =========================================================================

    fun onCardTapped(card: Card) {
        val state = _coreState.value
        val view = state.gameView ?: return
        if (view.winnerSeatIndex != null) return
        if (view.currentTurnSeat != view.mySeatIndex) {
            showToast(
                trText(
                    "Wait for your turn!",
                    "Sıranızı bekleyin!",
                    "Warte, bis du am Zug bist!",
                    "Attendez votre tour !",
                    "¡Espera tu turno!",
                    "请等待你的回合！"
                )
            )
            return
        }

        // Check quick legality on client view before opening suit dialog
        if (view.hasDrawnThisTurn && view.lastDrawnCardId != null && card.id != view.lastDrawnCardId) {
            showToast(
                trText(
                    "After drawing, you can only play the card you just drew or Pass.",
                    "Kart çektikten sonra yalnızca yeni çektiğiniz kartı oynayabilir veya Pas geçebilirsiniz.",
                    "Nach dem Ziehen darfst du nur die gezogene Karte spielen oder Passen.",
                    "Après avoir pioché, jouez uniquement la carte piochée ou Passez.",
                    "Tras robar, solo puedes jugar la carta recién robada o Pasar.",
                    "摸牌后只能打出刚摸到的牌或点击过牌。"
                )
            )
            return
        }
        if (view.pendingDrawCount > 0 && card.rank != Rank.SEVEN) {
            showToast(
                trText(
                    "Active +${view.pendingDrawCount} stack! Play a 7 to stack or tap Draw Pile.",
                    "Aktif +${view.pendingDrawCount} cezası var! Katlamak için 7 atın veya Desteye dokunun.",
                    "Aktiver +${view.pendingDrawCount}-Stapel! Spiele eine 7 oder tippe auf den Ziehstapel.",
                    "Cumul +${view.pendingDrawCount} actif ! Jouez un 7 ou touchez la pioche.",
                    "¡Acumulación +${view.pendingDrawCount} activa! Juega un 7 o toca el mazo.",
                    "当前有 +${view.pendingDrawCount} 罚牌！请出 7 叠加或点击摸牌堆。"
                )
            )
            return
        }
        if (view.pendingDrawCount == 0 &&
            card.rank != Rank.JACK &&
            card.suit != view.activeSuit &&
            card.rank != view.topDiscard.rank
        ) {
            showToast(
                trText(
                    "${card.shortLabel} doesn't match ${view.activeSuit.symbol} or ${view.topDiscard.rank.label}!",
                    "${card.shortLabel}, ${view.activeSuit.symbol} veya ${view.topDiscard.rank.label} ile eşleşmiyor!",
                    "${card.shortLabel} passt nicht zu ${view.activeSuit.symbol} oder ${view.topDiscard.rank.label}!",
                    "${card.shortLabel} ne correspond pas à ${view.activeSuit.symbol} ni à ${view.topDiscard.rank.label} !",
                    "¡${card.shortLabel} no coincide con ${view.activeSuit.symbol} ni ${view.topDiscard.rank.label}!",
                    "${card.shortLabel} 与 ${view.activeSuit.symbol} 或 ${view.topDiscard.rank.label} 不匹配！"
                )
            )
            return
        }

        // Jack (Vale) requires picking the new suit!
        if (card.rank == Rank.JACK) {
            _coreState.update { it.copy(pendingJackCard = card) }
            return
        }

        dispatchAction(
            ClientActionDto.PlayCard(
                cardId = card.id,
                chosenSuit = null,
                callTekInline = view.myTekArmed
            )
        )
    }

    fun onSuitChosenForJack(chosenSuit: Suit) {
        val jackCard = _coreState.value.pendingJackCard ?: return
        val tekArmed = _coreState.value.gameView?.myTekArmed == true
        _coreState.update { it.copy(pendingJackCard = null) }
        dispatchAction(
            ClientActionDto.PlayCard(
                cardId = jackCard.id,
                chosenSuit = chosenSuit,
                callTekInline = tekArmed
            )
        )
    }

    fun cancelJackSuitSelection() {
        _coreState.update { it.copy(pendingJackCard = null) }
    }

    fun onDrawOrPenaltyTapped() {
        dispatchAction(ClientActionDto.DrawOrPenalty)
    }

    fun onPassAfterDrawTapped() {
        dispatchAction(ClientActionDto.PassTurn)
    }

    fun onToggleTekTapped() {
        val view = _coreState.value.gameView ?: return
        if (view.myHand.size != 2) {
            showToast(
                trText(
                    "TEK! is called when you have 2 cards and are about to play down to 1.",
                    "TEK! elinizde 2 kart varken ve 1 karta düşmek üzereyken söylenir.",
                    "TEK! wird gerufen, wenn du 2 Karten hast und auf 1 Karte ablegst.",
                    "TEK ! s'annonce quand il vous reste 2 cartes avant d'en jouer une.",
                    "¡TEK! se anuncia cuando tienes 2 cartas y vas a quedarte con 1.",
                    "TEK！只能在手剩 2 张牌且即将出到剩 1 张时使用。"
                )
            )
            return
        }
        dispatchAction(ClientActionDto.SetTekArmed(!view.myTekArmed))
    }

    // =========================================================================
    // INTERNAL AUTHORITATIVE COORDINATOR & BOT ENGINE LOOP
    // =========================================================================

    private fun dispatchAction(action: ClientActionDto) {
        when (_coreState.value.role) {
            SessionRole.SOLO_HOST, SessionRole.BLUETOOTH_HOST -> {
                handleAuthoritativeAction(seatIndex = 0, action = action, originAddress = null)
            }

            SessionRole.BLUETOOTH_CLIENT -> {
                transport.sendToHost(WirePacket.ActionRequest(action))
            }

            SessionRole.NONE -> Unit
        }
    }

    private fun launchAuthoritativeMatch(seats: List<LobbySeat>) {
        botTurnJob?.cancel()
        val openerSeat = matchCounter.mod(4)
        matchCounter++

        engine.startNewMatch(
            lobbySeats = seats,
            startingSeat = openerSeat
        )

        _coreState.update {
            it.copy(
                screen = AppScreen.GAME_TABLE,
                pendingJackCard = null
            )
        }
        syncAllViewsAndScheduleBots()
    }

    private fun handleAuthoritativeAction(
        seatIndex: Int,
        action: ClientActionDto,
        originAddress: String?
    ) {
        val result = when (action) {
            is ClientActionDto.PlayCard -> engine.playCard(
                seatIndex = seatIndex,
                cardId = action.cardId,
                chosenSuit = action.chosenSuit,
                callTekInline = action.callTekInline
            )

            ClientActionDto.DrawOrPenalty -> engine.drawOrTakePenalty(seatIndex)
            ClientActionDto.PassTurn -> engine.passTurnAfterDraw(seatIndex)
            is ClientActionDto.SetTekArmed -> engine.setTekArmed(seatIndex, action.armed)
        }

        when (result) {
            is PisYediliEngine.MoveResult.Invalid -> {
                if (originAddress != null) {
                    transport.sendToClient(originAddress, WirePacket.ActionError(result.reason))
                } else {
                    showToast(result.reason)
                }
            }

            is PisYediliEngine.MoveResult.Success -> {
                syncAllViewsAndScheduleBots()
            }
        }
    }

    private fun syncAllViewsAndScheduleBots() {
        // 1. Update Host's local UI view (Seat 0)
        val hostView = engine.buildViewForSeat(0)
        _coreState.update { it.copy(gameView = hostView) }

        // 2. Push sanitized per-seat views to every connected Bluetooth client
        if (_coreState.value.role == SessionRole.BLUETOOTH_HOST) {
            for (passenger in connectedPassengers) {
                val clientView = engine.buildViewForSeat(passenger.seatIndex)
                transport.sendToClient(passenger.address, WirePacket.GameStateUpdate(clientView))
            }
        }

        // 3. If current turn belongs to a Bot (and match isn't over), schedule AI bot turn loop!
        scheduleBotTurnsIfNeeded()
    }

    private fun scheduleBotTurnsIfNeeded() {
        botTurnJob?.cancel()
        if (engine.isGameOver) return
        val currentSeat = engine.getSeats().getOrNull(engine.currentTurnSeat) ?: return
        if (!currentSeat.isBot) return

        botTurnJob = viewModelScope.launch {
            while (!engine.isGameOver) {
                val activeSeatIdx = engine.currentTurnSeat
                val activeSeat = engine.getSeats().getOrNull(activeSeatIdx) ?: break
                if (!activeSeat.isBot) break

                // Human-paced delay so passengers on the plane can watch each bot's move clearly
                delay(900L)
                if (engine.isGameOver || engine.currentTurnSeat != activeSeatIdx) break

                when (val decision = botAi.chooseMove(engine, activeSeatIdx)) {
                    is PisYediliBot.BotDecision.Play -> {
                        engine.playCard(
                            seatIndex = activeSeatIdx,
                            cardId = decision.card.id,
                            chosenSuit = decision.chosenSuit,
                            callTekInline = decision.callTek
                        )
                    }

                    PisYediliBot.BotDecision.DrawOrTakePenalty -> {
                        engine.drawOrTakePenalty(activeSeatIdx)
                    }

                    PisYediliBot.BotDecision.PassAfterDraw -> {
                        engine.passTurnAfterDraw(activeSeatIdx)
                    }
                }

                // Broadcast updated table state after every single bot step (including draw -> play!)
                val hostView = engine.buildViewForSeat(0)
                _coreState.update { it.copy(gameView = hostView) }
                if (_coreState.value.role == SessionRole.BLUETOOTH_HOST) {
                    for (passenger in connectedPassengers) {
                        val clientView = engine.buildViewForSeat(passenger.seatIndex)
                        transport.sendToClient(passenger.address, WirePacket.GameStateUpdate(clientView))
                    }
                }
            }
        }
    }

    // =========================================================================
    // TRANSPORT EVENT HANDLING (HOST & CLIENT)
    // =========================================================================

    private fun observeTransportEvents() {
        viewModelScope.launch {
            transport.events.collect { event ->
                when (event) {
                    is BluetoothTransportManager.TransportEvent.ClientSocketConnected -> {
                        // Wait for JoinHello packet with chosen playerName, or assign provisional seat
                        if (_coreState.value.screen != AppScreen.HOST_LOBBY) {
                            transport.sendToClient(
                                event.address,
                                WirePacket.JoinRejected(
                                    trText(
                                        "Match is already underway on this table!",
                                        "Bu masada maç zaten başladı!",
                                        "An diesem Tisch läuft bereits ein Spiel!",
                                        "Une partie est déjà en cours sur cette table !",
                                        "¡Ya hay una partida en curso en esta mesa!",
                                        "此牌桌对局已经开始！"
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
                                    pendingJackCard = null,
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
                                "¡La partida ya empezó!",
                                "对局已经开始！"
                            )
                        )
                    )
                    return
                }
                val passengerLabel = BluetoothTransportManager.defaultPassengerName()
                val existingIdx = connectedPassengers.indexOfFirst { it.address == address }
                if (existingIdx >= 0) {
                    connectedPassengers[existingIdx] = connectedPassengers[existingIdx].copy(
                        name = packet.playerName.ifBlank { "$passengerLabel ${existingIdx + 2}" }
                    )
                } else {
                    if (connectedPassengers.size >= 3) {
                        transport.sendToClient(
                            address,
                            WirePacket.JoinRejected(
                                trText(
                                    "All 4 seats are full!",
                                    "4 koltuğun tamamı dolu!",
                                    "Alle 4 Plätze sind besetzt!",
                                    "Les 4 sièges sont complets !",
                                    "¡Los 4 asientos están ocupados!",
                                    "4 个座位已满！"
                                )
                            )
                        )
                        return
                    }
                    val nextSeat = (1..3).first { candidate ->
                        connectedPassengers.none { it.seatIndex == candidate }
                    }
                    val joinedName = packet.playerName.ifBlank { "$passengerLabel ${nextSeat + 1}" }
                    connectedPassengers.add(
                        ConnectedPassenger(
                            address = address,
                            name = joinedName,
                            seatIndex = nextSeat
                        )
                    )
                    showToast(
                        trText(
                            "✈️ $joinedName joined Seat ${nextSeat + 1}!",
                            "✈️ $joinedName Koltuk ${nextSeat + 1}'e katıldı!",
                            "✈️ $joinedName hat Platz ${nextSeat + 1} belegt!",
                            "✈️ $joinedName a rejoint le Siège ${nextSeat + 1} !",
                            "✈️ ¡$joinedName se unió al Asiento ${nextSeat + 1}!",
                            "✈️ $joinedName 加入了座位 ${nextSeat + 1}！"
                        )
                    )
                }
                rebuildAndBroadcastLobby()
            }

            is WirePacket.ActionRequest -> {
                val passenger = connectedPassengers.firstOrNull { it.address == address } ?: return
                if (_coreState.value.screen == AppScreen.GAME_TABLE) {
                    handleAuthoritativeAction(
                        seatIndex = passenger.seatIndex,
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
        val removed = connectedPassengers.firstOrNull { it.address == address } ?: return
        connectedPassengers.removeAll { it.address == address }

        if (_coreState.value.screen == AppScreen.HOST_LOBBY) {
            showToast(
                trText(
                    "${removed.name} left the lobby.",
                    "${removed.name} lobiden ayrıldı.",
                    "${removed.name} hat die Lobby verlassen.",
                    "${removed.name} a quitté le salon.",
                    "${removed.name} salió de la sala.",
                    "${removed.name} 离开了大厅。"
                )
            )
            rebuildAndBroadcastLobby()
        } else if (_coreState.value.screen == AppScreen.GAME_TABLE) {
            val takeoverNote = engine.convertDisconnectedPlayerToBot(address)
            if (takeoverNote != null) {
                showToast(takeoverNote)
                syncAllViewsAndScheduleBots()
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
                        lobbySeats = packet.seats,
                        gameView = null
                    )
                }
            }

            is WirePacket.GameStateUpdate -> {
                _coreState.update {
                    it.copy(
                        screen = AppScreen.GAME_TABLE,
                        assignedSeat = packet.view.mySeatIndex,
                        gameView = packet.view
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
                        pendingJackCard = null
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
                        toastMessage = packet.reason
                    )
                }
            }

            else -> Unit
        }
    }

    private fun rebuildAndBroadcastLobby() {
        val hostName = effectivePlayerName()
        val seats = buildFourSeats(hostName = hostName, passengers = connectedPassengers)
        _coreState.update { it.copy(lobbySeats = seats) }
        for (passenger in connectedPassengers) {
            transport.sendToClient(
                passenger.address,
                WirePacket.LobbyUpdate(
                    hostName = hostName,
                    assignedSeat = passenger.seatIndex,
                    seats = seats
                )
            )
        }
    }

    private fun buildFourSeats(
        hostName: String,
        passengers: List<ConnectedPassenger>
    ): List<LobbySeat> {
        val botNames = PisYediliBot.localizedBotNames()
        var botIdx = 0
        return (0..3).map { seatIdx ->
            when {
                seatIdx == 0 -> LobbySeat(
                    seatIndex = 0,
                    name = hostName,
                    seatType = SeatType.HOST_HUMAN,
                    isConnected = true
                )

                else -> {
                    val human = passengers.firstOrNull { it.seatIndex == seatIdx }
                    if (human != null) {
                        LobbySeat(
                            seatIndex = seatIdx,
                            name = human.name,
                            seatType = SeatType.BLUETOOTH_HUMAN,
                            clientAddress = human.address,
                            isConnected = true
                        )
                    } else {
                        val botName = botNames[botIdx % botNames.size]
                        botIdx++
                        LobbySeat(
                            seatIndex = seatIdx,
                            name = botName,
                            seatType = SeatType.BOT,
                            isConnected = true
                        )
                    }
                }
            }
        }
    }

    private fun effectivePlayerName(): String {
        return _coreState.value.playerName.trim().ifBlank { BluetoothTransportManager.defaultPassengerName() }
    }

    private fun showToast(msg: String) {
        _coreState.update { it.copy(toastMessage = msg) }
    }

    override fun onCleared() {
        super.onCleared()
        transport.release()
    }
}

package com.dirtyseven.game.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.airplanemodegames.i18n.trText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredBluetoothDevice(
    val name: String,
    val address: String,
    val isPaired: Boolean
)

/**
 * Pure Android Bluetooth Classic RFCOMM multiplayer transport.
 *
 * Designed specifically for in-flight Airplane Mode + Bluetooth ON:
 * - Zero Wi-Fi, Hotspot, GPS/Location (on Android 12+), or internet requirement.
 * - Star topology: 1 Host phone accepts up to 3 Client phones; AI bots run on Host.
 * - Uses Insecure RFCOMM first (allows quick app-level connection without OS pairing dialog
 *   when discoverable) with automatic fallback to Secure RFCOMM for paired phones.
 */
@SuppressLint("MissingPermission")
class BluetoothTransportManager(
    private val appContext: Context
) {
    sealed interface TransportEvent {
        data class ClientSocketConnected(val address: String, val deviceName: String) : TransportEvent
        data class ClientDisconnected(val address: String) : TransportEvent
        data class PacketFromClient(val address: String, val packet: WirePacket) : TransportEvent
        data object ConnectedToHost : TransportEvent
        data class DisconnectedFromHost(val reason: String) : TransportEvent
        data class PacketFromHost(val packet: WirePacket) : TransportEvent
        data class TransportError(val message: String) : TransportEvent
    }

    private class PeerConnection(
        val address: String,
        val socket: BluetoothSocket,
        val readerJob: Job
    ) {
        private val writer = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))
        private val writeMutex = Mutex()

        suspend fun sendLine(line: String): Boolean = withContext(Dispatchers.IO) {
            writeMutex.withLock {
                try {
                    writer.write(line)
                    writer.newLine()
                    writer.flush()
                    true
                } catch (_: IOException) {
                    false
                }
            }
        }

        fun closeQuietly() {
            readerJob.cancel()
            try {
                socket.close()
            } catch (_: IOException) {
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _events = MutableSharedFlow<TransportEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<TransportEvent> = _events.asSharedFlow()

    private val _devices = MutableStateFlow<List<DiscoveredBluetoothDevice>>(emptyList())
    val devices: StateFlow<List<DiscoveredBluetoothDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(adapter?.isEnabled == true)
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val discoveredMap = ConcurrentHashMap<String, DiscoveredBluetoothDevice>()

    private var serverSocket: BluetoothServerSocket? = null
    private var acceptJob: Job? = null
    private val hostClients = ConcurrentHashMap<String, PeerConnection>()

    private var clientConnection: PeerConnection? = null
    private var receiverRegistered = false

    private val discoveryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                    if (device != null && hasConnectPermission()) {
                        val address = device.address ?: return
                        val rawName = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
                        val isBonded = runCatching { device.bondState == BluetoothDevice.BOND_BONDED }.getOrDefault(false)
                        val existing = discoveredMap[address]
                        val fallbackPhone = trText(
                            "Phone ($address)",
                            "Telefon ($address)",
                            "Telefon ($address)",
                            "Téléphone ($address)",
                            "Teléfono ($address)",
                            "手机 ($address)"
                        )
                        val displayName = rawName ?: existing?.name ?: fallbackPhone
                        discoveredMap[address] = DiscoveredBluetoothDevice(
                            name = displayName,
                            address = address,
                            isPaired = isBonded || (existing?.isPaired == true)
                        )
                        publishDeviceList()
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _isScanning.value = true
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                }

                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    _isBluetoothEnabled.value = (state == BluetoothAdapter.STATE_ON)
                }
            }
        }
    }

    init {
        registerReceiverIfNeeded()
    }

    fun isBluetoothSupported(): Boolean = adapter != null

    fun refreshBluetoothState() {
        _isBluetoothEnabled.value = adapter?.isEnabled == true
        if (hasConnectPermission()) {
            loadBondedDevices()
        }
    }

    fun hasAllRequiredPermissions(): Boolean {
        return requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(appContext, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getLocalDeviceName(): String {
        val fallback = defaultPassengerName()
        if (!hasConnectPermission()) return fallback
        return runCatching { adapter?.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
    }

    fun loadBondedDevices() {
        val bt = adapter ?: return
        if (!hasConnectPermission() || !bt.isEnabled) return
        runCatching {
            bt.bondedDevices?.forEach { device ->
                val addr = device.address ?: return@forEach
                val name = device.name?.takeIf { it.isNotBlank() } ?: trText(
                    "Paired Phone ($addr)",
                    "Eşleşmiş Telefon ($addr)",
                    "Gekoppeltes Telefon ($addr)",
                    "Téléphone appairé ($addr)",
                    "Teléfono vinculado ($addr)",
                    "已配对手机 ($addr)"
                )
                discoveredMap[addr] = DiscoveredBluetoothDevice(
                    name = name,
                    address = addr,
                    isPaired = true
                )
            }
            publishDeviceList()
        }
    }

    fun startDiscoveryScan() {
        val bt = adapter ?: run {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Bluetooth is not supported on this device.",
                        "Bu cihazda Bluetooth desteklenmiyor.",
                        "Bluetooth wird auf diesem Gerät nicht unterstützt.",
                        "Le Bluetooth n'est pas pris en charge sur cet appareil.",
                        "Bluetooth no es compatible con este dispositivo.",
                        "此设备不支持蓝牙。"
                    )
                )
            )
            return
        }
        if (!bt.isEnabled) {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Turn on Bluetooth first (works while Airplane Mode stays ON!).",
                        "Önce Bluetooth'u açın (Uçak Modu açıkken çalışır!).",
                        "Schalte zuerst Bluetooth ein (funktioniert auch im Flugmodus!).",
                        "Activez d'abord le Bluetooth (fonctionne en mode Avion !).",
                        "Activa primero el Bluetooth (¡funciona con el modo Avión activado!).",
                        "请先开启蓝牙（飞行模式下也可正常使用！）。"
                    )
                )
            )
            return
        }
        if (!hasAllRequiredPermissions()) {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Bluetooth permissions are required to scan nearby phones.",
                        "Yakındaki telefonları taramak için Bluetooth izinleri gereklidir.",
                        "Bluetooth-Berechtigungen sind erforderlich, um Geräte in der Nähe zu suchen.",
                        "Les autorisations Bluetooth sont requises pour scanner les téléphones proches.",
                        "Se requieren permisos de Bluetooth para buscar teléfonos cercanos.",
                        "扫描附近手机需要蓝牙权限。"
                    )
                )
            )
            return
        }

        registerReceiverIfNeeded()
        loadBondedDevices()

        runCatching {
            if (bt.isDiscovering) {
                bt.cancelDiscovery()
            }
            val started = bt.startDiscovery()
            _isScanning.value = started
            if (!started) {
                _events.tryEmit(
                    TransportEvent.TransportError(
                        trText(
                            "Scan couldn't start — check paired phones below or ask the Host to tap 'Visible'.",
                            "Tarama başlatılamadı — eşleşmiş telefonları kontrol edin veya Kurucudan 'Görünür' düğmesine basmasını isteyin.",
                            "Suche konnte nicht starten — prüfe gekoppelte Geräte oder bitte den Host auf 'Sichtbar' zu tippen.",
                            "Échec du scan — vérifiez les appareils appairés ou demandez à l'hôte d'appuyer sur « Visible ».",
                            "No se pudo iniciar el escaneo: revisa los vinculados o pide al anfitrión pulsar 'Visible'.",
                            "无法开始扫描 — 请查看下方已配对设备，或请房主点击“可见”。"
                        )
                    )
                )
            }
        }.onFailure { e ->
            val unknown = trText("Unknown", "Bilinmeyen", "Unbekannt", "Inconnu", "Desconocido", "未知")
            val detail = e.localizedMessage ?: unknown
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Scan error: $detail",
                        "Tarama hatası: $detail",
                        "Suchfehler: $detail",
                        "Erreur de scan : $detail",
                        "Error de escaneo: $detail",
                        "扫描错误：$detail"
                    )
                )
            )
        }
    }

    fun stopDiscoveryScan() {
        val bt = adapter ?: return
        if (!hasAllRequiredPermissions()) return
        runCatching {
            if (bt.isDiscovering) {
                bt.cancelDiscovery()
            }
        }
        _isScanning.value = false
    }

    /**
     * Starts the Host RFCOMM server socket accepting up to 3 passenger connections.
     */
    fun startHostServer(maxClients: Int = 3) {
        val bt = adapter ?: run {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Bluetooth hardware unavailable on this device.",
                        "Bu cihazda Bluetooth donanımı kullanılamıyor.",
                        "Bluetooth-Hardware auf diesem Gerät nicht verfügbar.",
                        "Matériel Bluetooth indisponible sur cet appareil.",
                        "Hardware Bluetooth no disponible en este dispositivo.",
                        "此设备无可用蓝牙硬件。"
                    )
                )
            )
            return
        }
        if (!bt.isEnabled) {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Please enable Bluetooth first.",
                        "Lütfen önce Bluetooth'u etkinleştirin.",
                        "Bitte aktiviere zuerst Bluetooth.",
                        "Veuillez d'abord activer le Bluetooth.",
                        "Por favor, activa primero el Bluetooth.",
                        "请先开启蓝牙。"
                    )
                )
            )
            return
        }
        if (!hasAllRequiredPermissions()) {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Bluetooth permissions not granted.",
                        "Bluetooth izinleri verilmedi.",
                        "Bluetooth-Berechtigungen nicht erteilt.",
                        "Autorisations Bluetooth non accordées.",
                        "Permisos de Bluetooth no concedidos.",
                        "未授予蓝牙权限。"
                    )
                )
            )
            return
        }

        stopAll()

        acceptJob = scope.launch {
            val openedServer = try {
                bt.listenUsingInsecureRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
            } catch (_: IOException) {
                try {
                    bt.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
                } catch (e: IOException) {
                    _events.emit(
                        TransportEvent.TransportError(
                            trText(
                                "Could not open Bluetooth table: ${e.localizedMessage}",
                                "Bluetooth masası açılamadı: ${e.localizedMessage}",
                                "Bluetooth-Tisch konnte nicht geöffnet werden: ${e.localizedMessage}",
                                "Impossible d'ouvrir la table Bluetooth : ${e.localizedMessage}",
                                "No se pudo abrir la mesa Bluetooth: ${e.localizedMessage}",
                                "无法创建蓝牙牌桌：${e.localizedMessage}"
                            )
                        )
                    )
                    return@launch
                }
            }
            serverSocket = openedServer

            while (isActive) {
                val socket = try {
                    openedServer.accept()
                } catch (_: IOException) {
                    break
                } ?: continue

                val remoteAddress = socket.remoteDevice?.address ?: continue
                val remoteName = runCatching { socket.remoteDevice?.name }.getOrNull() ?: defaultPassengerName()

                if (hostClients.size >= maxClients && !hostClients.containsKey(remoteAddress)) {
                    // Politely notify client that the 4-seat table is full
                    runCatching {
                        val writer = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))
                        writer.write(
                            WireJson.encode(
                                WirePacket.JoinRejected(
                                    trText(
                                        "Table already has 4 human players!",
                                        "Masada zaten 4 insan oyuncu var!",
                                        "Am Tisch sitzen bereits 4 menschliche Spieler!",
                                        "La table compte déjà 4 joueurs humains !",
                                        "¡La mesa ya tiene 4 jugadores humanos!",
                                        "牌桌已有 4 名真人玩家！"
                                    )
                                )
                            )
                        )
                        writer.newLine()
                        writer.flush()
                        socket.close()
                    }
                    continue
                }

                // Replace stale connection from same MAC if reconnecting
                hostClients.remove(remoteAddress)?.closeQuietly()

                val readerJob = launchClientReaderOnHost(remoteAddress, socket)
                hostClients[remoteAddress] = PeerConnection(remoteAddress, socket, readerJob)
                _events.emit(TransportEvent.ClientSocketConnected(remoteAddress, remoteName))
            }
        }
    }

    private fun launchClientReaderOnHost(address: String, socket: BluetoothSocket): Job {
        return scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    runCatching { WireJson.decode(line) }
                        .onSuccess { packet ->
                            _events.emit(TransportEvent.PacketFromClient(address, packet))
                        }
                }
            } catch (_: IOException) {
                // Socket closed or passenger went out of range
            } finally {
                hostClients.remove(address)?.closeQuietly()
                _events.emit(TransportEvent.ClientDisconnected(address))
            }
        }
    }

    fun sendToClient(address: String, packet: WirePacket) {
        val peer = hostClients[address] ?: return
        val encoded = WireJson.encode(packet)
        scope.launch {
            peer.sendLine(encoded)
        }
    }

    fun broadcastToAllClients(packet: WirePacket) {
        val encoded = WireJson.encode(packet)
        hostClients.values.forEach { peer ->
            scope.launch {
                peer.sendLine(encoded)
            }
        }
    }

    /**
     * Connects a passenger Client phone to the Host's Bluetooth address.
     */
    fun connectToHost(hostAddress: String) {
        val bt = adapter ?: run {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Bluetooth unavailable.",
                        "Bluetooth kullanılamıyor.",
                        "Bluetooth nicht verfügbar.",
                        "Bluetooth indisponible.",
                        "Bluetooth no disponible.",
                        "蓝牙不可用。"
                    )
                )
            )
            return
        }
        if (!bt.isEnabled) {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Please enable Bluetooth first.",
                        "Lütfen önce Bluetooth'u etkinleştirin.",
                        "Bitte aktiviere zuerst Bluetooth.",
                        "Veuillez d'abord activer le Bluetooth.",
                        "Por favor, activa primero el Bluetooth.",
                        "请先开启蓝牙。"
                    )
                )
            )
            return
        }
        if (!hasAllRequiredPermissions()) {
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Bluetooth permissions required.",
                        "Bluetooth izinleri gerekli.",
                        "Bluetooth-Berechtigungen erforderlich.",
                        "Autorisations Bluetooth requises.",
                        "Se requieren permisos de Bluetooth.",
                        "需要蓝牙权限。"
                    )
                )
            )
            return
        }

        stopAll()

        scope.launch {
            runCatching { if (bt.isDiscovering) bt.cancelDiscovery() }
            _isScanning.value = false

            val remoteDevice = try {
                bt.getRemoteDevice(hostAddress)
            } catch (e: IllegalArgumentException) {
                _events.emit(
                    TransportEvent.TransportError(
                        trText(
                            "Invalid Bluetooth address: $hostAddress",
                            "Geçersiz Bluetooth adresi: $hostAddress",
                            "Ungültige Bluetooth-Adresse: $hostAddress",
                            "Adresse Bluetooth invalide : $hostAddress",
                            "Dirección Bluetooth no válida: $hostAddress",
                            "无效的蓝牙地址：$hostAddress"
                        )
                    )
                )
                return@launch
            }

            // Try Insecure RFCOMM first (matches Host default), fall back to Secure RFCOMM
            val connectedSocket = tryConnectSocket(remoteDevice, insecure = true)
                ?: tryConnectSocket(remoteDevice, insecure = false)

            if (connectedSocket == null) {
                _events.emit(
                    TransportEvent.TransportError(
                        trText(
                            "Could not connect to Host table. Make sure the Host opened 'Host Table'!",
                            "Kurucu masasına bağlanılamadı. Kurucunun 'Masa Kur' ekranını açtığından emin olun!",
                            "Verbindung zum Host-Tisch fehlgeschlagen. Stelle sicher, dass der Host 'Tisch erstellen' geöffnet hat!",
                            "Impossible de rejoindre la table. Vérifiez que l'hôte a ouvert « Créer une table » !",
                            "No se pudo conectar a la mesa. ¡Asegúrate de que el anfitrión abrió 'Crear mesa'!",
                            "无法连接到房主牌桌，请确认房主已打开“创建牌桌”！"
                        )
                    )
                )
                return@launch
            }

            val readerJob = scope.launch {
                try {
                    val reader = BufferedReader(InputStreamReader(connectedSocket.inputStream, Charsets.UTF_8))
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        if (line.isBlank()) continue
                        runCatching { WireJson.decode(line) }
                            .onSuccess { packet ->
                                _events.emit(TransportEvent.PacketFromHost(packet))
                            }
                    }
                } catch (_: IOException) {
                    // Host closed connection
                } finally {
                    clientConnection?.closeQuietly()
                    clientConnection = null
                    _events.emit(
                        TransportEvent.DisconnectedFromHost(
                            trText(
                                "Disconnected from Host table.",
                                "Kurucu masasından bağlantı kesildi.",
                                "Verbindung zum Host-Tisch getrennt.",
                                "Déconnecté de la table de l'hôte.",
                                "Desconectado de la mesa del anfitrión.",
                                "已与房主牌桌断开连接。"
                            )
                        )
                    )
                }
            }

            clientConnection = PeerConnection(hostAddress, connectedSocket, readerJob)
            _events.emit(TransportEvent.ConnectedToHost)
        }
    }

    private fun tryConnectSocket(device: BluetoothDevice, insecure: Boolean): BluetoothSocket? {
        var socket: BluetoothSocket? = null
        return try {
            socket = if (insecure) {
                device.createInsecureRfcommSocketToServiceRecord(SERVICE_UUID)
            } else {
                device.createRfcommSocketToServiceRecord(SERVICE_UUID)
            }
            socket.connect()
            socket
        } catch (_: IOException) {
            try {
                socket?.close()
            } catch (_: IOException) {
            }
            null
        }
    }

    fun sendToHost(packet: WirePacket) {
        val conn = clientConnection ?: return
        val encoded = WireJson.encode(packet)
        scope.launch {
            conn.sendLine(encoded)
        }
    }

    fun stopAll() {
        stopDiscoveryScan()
        try {
            serverSocket?.close()
        } catch (_: IOException) {
        }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null

        hostClients.values.forEach { it.closeQuietly() }
        hostClients.clear()

        clientConnection?.closeQuietly()
        clientConnection = null
    }

    fun release() {
        stopAll()
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(discoveryReceiver) }
            receiverRegistered = false
        }
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(discoveryReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            appContext.registerReceiver(discoveryReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun publishDeviceList() {
        _devices.value = discoveredMap.values
            .sortedWith(compareByDescending<DiscoveredBluetoothDevice> { it.isPaired }.thenBy { it.name })
    }

    companion object {
        const val SERVICE_NAME = "DirtySevenPlaneTable"
        val SERVICE_UUID: UUID = UUID.fromString("d7c0ffee-7777-4f1a-9b2e-000000000007")

        val DEFAULT_PASSENGER_NAMES = setOf(
            "Passenger", "Yolcu", "Passagier", "Passager", "Pasajero", "乘客",
            "Player 1", "Oyuncu 1", "Spieler 1", "Joueur 1", "Jugador 1", "玩家 1"
        )

        fun defaultPassengerName(): String = trText(
            "Passenger",
            "Yolcu",
            "Passagier",
            "Passager",
            "Pasajero",
            "乘客"
        )

        fun requiredPermissions(): List<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                listOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_ADVERTISE
                )
            } else {
                listOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            }
        }
    }
}

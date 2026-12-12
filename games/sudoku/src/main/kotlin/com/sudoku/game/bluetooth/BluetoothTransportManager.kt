package com.sudoku.game.bluetooth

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
 * Dedicated Bluetooth Classic RFCOMM transport for 2-Player Sudoku Duel.
 * Isolated UUID guarantees zero collisions with Okey, Tavla, Dirty Seven, or Minesweeper.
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
                        val displayName = rawName ?: existing?.name ?: trText(
                            "Phone ($address)",
                            "Telefon ($address)",
                            "Telefon ($address)",
                            "Téléphone ($address)",
                            "Teléfono ($address)",
                            "手机 ($address)"
                        )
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
        val fallback = defaultPlayerName()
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
                        "Turn on Bluetooth first.",
                        "Önce Bluetooth'u açın.",
                        "Schalte zuerst Bluetooth ein.",
                        "Activez d'abord le Bluetooth.",
                        "Activa primero el Bluetooth.",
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

        registerReceiverIfNeeded()
        loadBondedDevices()

        runCatching {
            if (bt.isDiscovering) {
                bt.cancelDiscovery()
            }
            val started = bt.startDiscovery()
            _isScanning.value = started
        }.onFailure { e ->
            val detail = e.localizedMessage ?: trText(
                "Unknown",
                "Bilinmeyen",
                "Unbekannt",
                "Inconnu",
                "Desconocido",
                "未知"
            )
            _events.tryEmit(
                TransportEvent.TransportError(
                    trText(
                        "Scan error: $detail",
                        "Tarama hatası: $detail",
                        "Scanfehler: $detail",
                        "Erreur d'analyse : $detail",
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

    fun startHostServer(maxClients: Int = 1) {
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
        if (!bt.isEnabled || !hasAllRequiredPermissions()) return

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
                                "Could not open Bluetooth duel: ${e.localizedMessage}",
                                "Bluetooth düellosu açılamadı: ${e.localizedMessage}",
                                "Bluetooth-Duell konnte nicht geöffnet werden: ${e.localizedMessage}",
                                "Impossible d'ouvrir le duel Bluetooth : ${e.localizedMessage}",
                                "No se pudo abrir el duelo Bluetooth: ${e.localizedMessage}",
                                "无法开启蓝牙对决：${e.localizedMessage}"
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
                val remoteName = runCatching { socket.remoteDevice?.name }.getOrNull() ?: defaultPlayer2Name()

                if (hostClients.size >= maxClients && !hostClients.containsKey(remoteAddress)) {
                    runCatching {
                        val writer = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))
                        writer.write(
                            WireJson.encode(
                                WirePacket.JoinRejected(
                                    trText(
                                        "Sudoku duel is already full.",
                                        "Sudoku düellosu zaten dolu.",
                                        "Das Sudoku-Duell ist bereits voll.",
                                        "Le duel Sudoku est déjà complet.",
                                        "El duelo de Sudoku ya está lleno.",
                                        "数独对决已满。"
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
            } finally {
                hostClients.remove(address)?.closeQuietly()
                _events.emit(TransportEvent.ClientDisconnected(address))
            }
        }
    }

    fun sendToClient(address: String, packet: WirePacket) {
        val peer = hostClients[address] ?: return
        val encoded = WireJson.encode(packet)
        scope.launch { peer.sendLine(encoded) }
    }

    fun broadcastToAllClients(packet: WirePacket) {
        val encoded = WireJson.encode(packet)
        hostClients.values.forEach { peer ->
            scope.launch { peer.sendLine(encoded) }
        }
    }

    fun connectToHost(hostAddress: String) {
        val bt = adapter ?: return
        if (!bt.isEnabled || !hasAllRequiredPermissions()) return

        stopAll()

        scope.launch {
            runCatching { if (bt.isDiscovering) bt.cancelDiscovery() }
            _isScanning.value = false

            val remoteDevice = try {
                bt.getRemoteDevice(hostAddress)
            } catch (_: IllegalArgumentException) {
                _events.emit(
                    TransportEvent.TransportError(
                        trText(
                            "Invalid Bluetooth address.",
                            "Geçersiz Bluetooth adresi.",
                            "Ungültige Bluetooth-Adresse.",
                            "Adresse Bluetooth invalide.",
                            "Dirección Bluetooth no válida.",
                            "无效的蓝牙地址。"
                        )
                    )
                )
                return@launch
            }

            val connectedSocket = tryConnectSocket(remoteDevice, insecure = true)
                ?: tryConnectSocket(remoteDevice, insecure = false)

            if (connectedSocket == null) {
                _events.emit(
                    TransportEvent.TransportError(
                        trText(
                            "Could not connect. Make sure Host opened Host Duel.",
                            "Bağlanılamadı. Kurucunun Düello Kur ekranını açtığından emin olun.",
                            "Verbindung fehlgeschlagen. Stelle sicher, dass der Host „Duell hosten“ geöffnet hat.",
                            "Connexion impossible. Vérifiez que l'hôte a ouvert Héberger un duel.",
                            "No se pudo conectar. Asegúrate de que el anfitrión abrió Crear duelo.",
                            "无法连接，请确认房主已打开创建对决。"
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
                } finally {
                    clientConnection?.closeQuietly()
                    clientConnection = null
                    _events.emit(
                        TransportEvent.DisconnectedFromHost(
                            trText(
                                "Disconnected from Host.",
                                "Kurucu ile bağlantı kesildi.",
                                "Verbindung zum Host getrennt.",
                                "Déconnecté de l'hôte.",
                                "Desconectado del anfitrión.",
                                "已与房主断开连接。"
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
        scope.launch { conn.sendLine(encoded) }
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
        const val SERVICE_NAME = "SudokuPlaneGrid"
        val SERVICE_UUID: UUID = UUID.fromString("5d0c0999-4444-4e5b-bf2c-000000005d0c")

        private val DEFAULT_PLAYER_NAMES = setOf(
            "Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家",
            "Player 1", "Oyuncu 1", "Spieler 1", "Joueur 1", "Jugador 1", "玩家 1"
        )

        fun defaultPlayerName(): String =
            trText("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")

        fun defaultPlayer1Name(): String =
            trText("Player 1", "Oyuncu 1", "Spieler 1", "Joueur 1", "Jugador 1", "玩家 1")

        fun defaultPlayer2Name(): String =
            trText("Player 2", "Oyuncu 2", "Spieler 2", "Joueur 2", "Jugador 2", "玩家 2")

        fun isDefaultPlayerName(name: String): Boolean = name.trim() in DEFAULT_PLAYER_NAMES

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

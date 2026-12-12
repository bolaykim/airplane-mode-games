package com.dirtyseven.game.ui.screens

import android.app.Activity
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.dirtyseven.game.bluetooth.DiscoveredBluetoothDevice
import com.dirtyseven.game.model.LobbySeat
import com.dirtyseven.game.model.SeatType
import com.dirtyseven.game.ui.SessionUiState

private val BgDeep = Color(0xFF070C1B)
private val BgMid = Color(0xFF101B38)
private val GlassCard = Color(0xFF162447)
private val GlassBorder = Color(0xFF263B6E)
private val SkyPrimary = Color(0xFF38BDF8)
private val TealAccent = Color(0xFF2DD4BF)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun HomeScreen(
    state: SessionUiState,
    hasPermissions: Boolean,
    onPlayerNameChange: (String) -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onHostBluetoothTable: () -> Unit,
    onJoinBluetoothTable: () -> Unit,
    onStartSoloMatch: () -> Unit,
    onOpenRules: () -> Unit
) {
    val context = LocalContext.current
    var showNameDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgMid, BgDeep)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SkyPrimary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.22f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.22f),
                radius = size.width * 0.65f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sleek Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                D7IconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                    onClick = { (context as? Activity)?.finish() }
                )

                Surface(
                    onClick = { showNameDialog = true },
                    shape = CircleShape,
                    color = GlassCard,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = SkyPrimary, modifier = Modifier.size(15.dp))
                        Text(
                            text = state.playerName.ifBlank { tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家") },
                            color = TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(Icons.Rounded.Edit, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                    }
                }

                D7IconButton(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = tr("Rules", "Kurallar", "Regeln", "Règles", "Reglas", "规则"),
                    onClick = onOpenRules
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            DirtySevenEntryArt(modifier = Modifier.size(124.dp))

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = tr("Dirty Seven", "Pis Yedili", "Dirty Seven", "Sept Sale", "Siete Sucio", "疯狂七"),
                color = TextWhite,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = tr(
                    "4-Seat Tactical Card Clash",
                    "4 Kişilik Taktiksel Kart Düellosu",
                    "Taktisches Kartenduell für 4 Spieler",
                    "Duel de cartes tactique à 4 joueurs",
                    "Duelo táctico de cartas para 4",
                    "4人策略纸牌对决"
                ),
                color = TextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Primary Hero CTA
            D7HeroCta(
                title = tr("Play Solo", "Tek Oyna", "Solo spielen", "Jouer en solo", "Jugar solo", "单人游戏"),
                subtitle = tr(
                    "Instant match vs 3 AI opponents",
                    "3 yapay zekaya karşı hızlı maç",
                    "Sofortspiel gegen 3 KI-Gegner",
                    "Partie immédiate contre 3 IA",
                    "Partida rápida contra 3 IA",
                    "立即对战 3 名 AI 对手"
                ),
                onClick = onStartSoloMatch
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Bluetooth Bento
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                D7ModeTile(
                    title = tr("Host Table", "Masa Kur", "Tisch erstellen", "Créer une table", "Crear mesa", "创建牌桌"),
                    subtitle = tr("Bluetooth • 2–4P", "Bluetooth • 2–4K", "Bluetooth • 2–4Sp.", "Bluetooth • 2–4J", "Bluetooth • 2–4J", "蓝牙 • 2–4人"),
                    icon = Icons.Rounded.Bluetooth,
                    accent = TealAccent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onHostBluetoothTable()
                    }
                )

                D7ModeTile(
                    title = tr("Join Table", "Masaya Katıl", "Tisch beitreten", "Rejoindre", "Unirse a mesa", "加入牌桌"),
                    subtitle = tr("Scan Nearby", "Yakındakileri Tara", "In der Nähe suchen", "Scanner à proximité", "Buscar cerca", "扫描附近"),
                    icon = Icons.Rounded.BluetoothSearching,
                    accent = Color(0xFFFBBF24),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onJoinBluetoothTable()
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showNameDialog) {
        D7NameDialog(
            currentName = state.playerName,
            onSave = {
                onPlayerNameChange(it)
                showNameDialog = false
            },
            onDismiss = { showNameDialog = false }
        )
    }
}

@Composable
private fun DirtySevenEntryArt(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left sapphire card back
        rotate(-14f, pivot = Offset(w * 0.38f, h * 0.56f)) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.38f),
                topLeft = Offset(w * 0.16f, h * 0.17f),
                size = Size(w * 0.46f, h * 0.66f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF1E3A8A))),
                topLeft = Offset(w * 0.14f, h * 0.14f),
                size = Size(w * 0.46f, h * 0.66f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.3f),
                topLeft = Offset(w * 0.18f, h * 0.18f),
                size = Size(w * 0.38f, h * 0.58f),
                cornerRadius = CornerRadius(15f, 15f),
                style = Stroke(width = 2f)
            )
        }

        // Front 7 of Hearts card
        rotate(9f, pivot = Offset(w * 0.60f, h * 0.54f)) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.42f),
                topLeft = Offset(w * 0.39f, h * 0.19f),
                size = Size(w * 0.48f, h * 0.68f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9))),
                topLeft = Offset(w * 0.37f, h * 0.16f),
                size = Size(w * 0.48f, h * 0.68f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            val rank = measurer.measure(
                "7",
                TextStyle(color = Color(0xFFE11D48), fontSize = 22.sp, fontWeight = FontWeight.Black)
            )
            drawText(rank, topLeft = Offset(w * 0.44f, h * 0.21f))
            val heart = measurer.measure(
                "♥",
                TextStyle(color = Color(0xFFE11D48), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            )
            drawText(heart, topLeft = Offset(w * 0.61f - heart.size.width / 2f, h * 0.45f))
        }
    }
}

@Composable
private fun D7IconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = GlassCard,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = TextWhite, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun D7HeroCta(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "d7Cta"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SkyPrimary),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(title, color = BgDeep, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, color = BgDeep.copy(alpha = 0.72f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(BgDeep.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = BgDeep, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun D7ModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, color = TextWhite, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = TextMuted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun D7NameDialog(
    currentName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(currentName) }
    val defaultPlayerName = tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = GlassCard,
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    tr("Player Name", "Oyuncu Adı", "Spielername", "Nom du joueur", "Nombre del jugador", "玩家名称"),
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(18) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = SkyPrimary,
                        unfocusedBorderColor = GlassBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(tr("Cancel", "İptal", "Abbrechen", "Annuler", "Cancelar", "取消"), color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(draft.trim().ifBlank { defaultPlayerName }) },
                        colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary, contentColor = BgDeep),
                        shape = CircleShape
                    ) {
                        Text(tr("Save", "Kaydet", "Speichern", "Enregistrer", "Guardar", "保存"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HostLobbyScreen(
    state: SessionUiState,
    onMakeDiscoverable: () -> Unit,
    onStartMatch: () -> Unit,
    onCancel: () -> Unit
) {
    val humanCount = state.lobbySeats.count { it.seatType != SeatType.BOT }
    val botCount = 4 - humanCount

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgMid, BgDeep)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    D7IconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("Close", "Kapat", "Schließen", "Fermer", "Cerrar", "关闭"),
                        onClick = onCancel
                    )

                    Text(
                        tr("Table Lobby", "Masa Lobisi", "Tisch-Lobby", "Salon de la table", "Sala de mesa", "牌桌大厅"),
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        onClick = onMakeDiscoverable,
                        shape = CircleShape,
                        color = TealAccent.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Visibility, null, tint = TealAccent, modifier = Modifier.size(15.dp))
                            Text(
                                tr("Visible", "Görünür", "Sichtbar", "Visible", "Visible", "可见"),
                                color = TealAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                state.lobbySeats.forEach { seat ->
                    LobbySeatRow(seat = seat, isMe = seat.seatIndex == 0)
                }
            }

            Button(
                onClick = onStartMatch,
                colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary, contentColor = BgDeep),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr(
                        "Deal Cards ($humanCount Human • $botCount AI)",
                        "Kartları Dağıt ($humanCount İnsan • $botCount YZ)",
                        "Karten geben ($humanCount Mensch • $botCount KI)",
                        "Distribuer ($humanCount Humain • $botCount IA)",
                        "Repartir ($humanCount Humano • $botCount IA)",
                        "发牌（$humanCount 真人 • $botCount AI）"
                    ),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun JoinLobbyScreen(
    state: SessionUiState,
    onRescan: () -> Unit,
    onSelectHost: (DiscoveredBluetoothDevice) -> Unit,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgMid, BgDeep)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                D7IconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                    onClick = onCancel
                )

                Text(
                    text = if (state.connectedHostName != null) {
                        tr(
                            "${state.connectedHostName}'s Table",
                            "${state.connectedHostName} Masası",
                            "Tisch von ${state.connectedHostName}",
                            "Table de ${state.connectedHostName}",
                            "Mesa de ${state.connectedHostName}",
                            "${state.connectedHostName} 的牌桌"
                        )
                    } else {
                        tr("Nearby Tables", "Yakındaki Masalar", "Tische in der Nähe", "Tables à proximité", "Mesas cercanas", "附近的牌桌")
                    },
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (state.connectedHostName == null) {
                    IconButton(onClick = onRescan) {
                        if (state.isScanningDevices) {
                            CircularProgressIndicator(color = SkyPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = tr("Rescan", "Yeniden Tara", "Neu suchen", "Actualiser", "Reescanear", "重新扫描"),
                                tint = SkyPrimary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }

            if (state.connectedHostName != null) {
                state.lobbySeats.forEach { seat ->
                    LobbySeatRow(seat = seat, isMe = seat.seatIndex == state.assignedSeat)
                }
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GlassCard,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = SkyPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Text(
                            tr(
                                "Waiting for host to deal…",
                                "Kurucunun kart dağıtması bekleniyor…",
                                "Warte auf Kartengeben des Hosts…",
                                "En attente de la donne de l'hôte…",
                                "Esperando a que el anfitrión reparta…",
                                "等待房主发牌…"
                            ),
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                if (state.isConnectingClient) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCard,
                        border = BorderStroke(1.dp, SkyPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = SkyPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                            Text(
                                tr("Connecting…", "Bağlanıyor…", "Verbinde…", "Connexion…", "Conectando…", "正在连接…"),
                                color = TextWhite
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.discoveredDevices.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Radar, null, tint = TextMuted, modifier = Modifier.size(40.dp))
                                Text(
                                    text = if (state.isScanningDevices) {
                                        tr(
                                            "Scanning nearby devices…",
                                            "Yakındaki cihazlar taranıyor…",
                                            "Suche Geräte in der Nähe…",
                                            "Recherche d'appareils à proximité…",
                                            "Buscando dispositivos cercanos…",
                                            "正在扫描附近设备…"
                                        )
                                    } else {
                                        tr(
                                            "No tables found yet",
                                            "Henüz masa bulunamadı",
                                            "Noch keine Tische gefunden",
                                            "Aucune table trouvée",
                                            "Aún no se encontraron mesas",
                                            "暂未发现牌桌"
                                        )
                                    },
                                    color = TextMuted,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        items(state.discoveredDevices, key = { it.address }) { device ->
                            Surface(
                                onClick = { if (!state.isConnectingClient) onSelectHost(device) },
                                shape = RoundedCornerShape(18.dp),
                                color = GlassCard,
                                border = BorderStroke(1.dp, if (device.isPaired) SkyPrimary.copy(alpha = 0.4f) else GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(TealAccent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Bluetooth, null, tint = TealAccent, modifier = Modifier.size(18.dp))
                                        }
                                        Column {
                                            Text(device.name, color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = if (device.isPaired) {
                                                    tr("Paired", "Eşleşmiş", "Gekoppelt", "Appairé", "Vinculado", "已配对")
                                                } else {
                                                    tr("Nearby", "Yakında", "In der Nähe", "À proximité", "Cerca", "附近")
                                                },
                                                color = TextMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Surface(shape = CircleShape, color = SkyPrimary.copy(alpha = 0.16f)) {
                                        Text(
                                            text = tr("Join", "Katıl", "Beitreten", "Rejoindre", "Unirse", "加入"),
                                            color = SkyPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbySeatRow(seat: LobbySeat, isMe: Boolean) {
    val badge = when (seat.seatType) {
        SeatType.HOST_HUMAN -> tr("Host", "Kurucu", "Host", "Hôte", "Anfitrión", "房主")
        SeatType.BLUETOOTH_HUMAN -> tr("Connected", "Bağlı", "Verbunden", "Connecté", "Conectado", "已连接")
        SeatType.BOT -> tr("AI Bot", "YZ Bot", "KI-Bot", "Bot IA", "Bot IA", "AI 机器人")
    }
    val badgeColor = when (seat.seatType) {
        SeatType.HOST_HUMAN -> SkyPrimary
        SeatType.BLUETOOTH_HUMAN -> TealAccent
        SeatType.BOT -> TextMuted
    }
    val icon = when (seat.seatType) {
        SeatType.HOST_HUMAN -> Icons.Rounded.Person
        SeatType.BLUETOOTH_HUMAN -> Icons.Rounded.Bluetooth
        SeatType.BOT -> Icons.Rounded.SmartToy
    }
    val youSuffix = if (isMe) tr(" (You)", " (Sen)", " (Du)", " (Vous)", " (Tú)", "（你）") else ""

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, if (isMe) SkyPrimary.copy(alpha = 0.6f) else GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = badgeColor, modifier = Modifier.size(19.dp))
                }
                Column {
                    Text(
                        text = seat.name + youSuffix,
                        color = TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(
                            "Seat ${seat.seatIndex + 1}",
                            "Koltuk ${seat.seatIndex + 1}",
                            "Platz ${seat.seatIndex + 1}",
                            "Siège ${seat.seatIndex + 1}",
                            "Asiento ${seat.seatIndex + 1}",
                            "座位 ${seat.seatIndex + 1}"
                        ),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = badgeColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badge,
                    color = badgeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = GlassCard,
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    tr(
                        "How to Play Dirty Seven",
                        "Pis Yedili Nasıl Oynanır?",
                        "Spielregeln: Dirty Seven",
                        "Comment jouer à Sept Sale",
                        "Cómo jugar a Siete Sucio",
                        "疯狂七玩法规则"
                    ),
                    color = TextWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                RuleItem(
                    tr("Goal", "Amaç", "Ziel", "Objectif", "Objetivo", "目标"),
                    tr(
                        "Empty all cards from your hand first.",
                        "Elindeki tüm kartları ilk bitiren oyuncu kazanır.",
                        "Leere als Erster alle Karten auf deiner Hand.",
                        "Soyez le premier à vider toutes vos cartes.",
                        "Sé el primero en quedarte sin cartas en la mano.",
                        "最先出完手中所有牌即可获胜。"
                    )
                )
                RuleItem(
                    tr("Matching", "Eşleştirme", "Ablegen", "Correspondance", "Coincidencia", "出牌规则"),
                    tr(
                        "Match the active Suit or the top card's Rank.",
                        "Aktif rengi (simgeyi) veya yerdeki üst kartın değerini eşleştirin.",
                        "Spiele dieselbe Farbe oder denselben Wert wie die oberste Karte.",
                        "Jouez la couleur active ou la même valeur que la carte du dessus.",
                        "Coincide con el palo activo o el valor de la carta superior.",
                        "打出与当前花色相同或与牌堆顶点数相同的牌。"
                    )
                )
                RuleItem(
                    tr("7 (+3 Stack)", "7 (+3 Ceza)", "7 (+3 Stapel)", "7 (Cumul +3)", "7 (Acumula +3)", "7（+3 叠加）"),
                    tr(
                        "Next player draws 3 unless they stack another 7 (+6, +9, +12).",
                        "Sıradaki oyuncu başka bir 7 atmazsa 3 kart çeker (7'ler +6, +9, +12 birikir).",
                        "Der nächste Spieler zieht 3 Karten, außer er legt eine weitere 7 (+6, +9, +12).",
                        "Le joueur suivant pioche 3 cartes sauf s'il empile un autre 7 (+6, +9, +12).",
                        "El siguiente roba 3 cartas a menos que apile otro 7 (+6, +9, +12).",
                        "下家罚摸 3 张牌，除非继续叠加 7（+6、+9、+12）。"
                    )
                )
                RuleItem(
                    tr("Jack (Wild)", "Vale (Joker)", "Bube (Farbwahl)", "Valet (Joker)", "Jota (Comodín)", "J（万能变花）"),
                    tr(
                        "Play on any non-penalty turn to pick the new Suit.",
                        "Aktif 7 cezası yokken istediğiniz zaman atıp yeni rengi belirleyin.",
                        "In jedem Zug ohne 7er-Strafe spielbar, um die neue Farbe zu wählen.",
                        "Jouez hors pénalité de 7 pour choisir la nouvelle couleur.",
                        "Juégala en cualquier turno sin penalización para elegir nuevo palo.",
                        "在无 +3 罚牌时可随时打出，并指定新的当前花色。"
                    )
                )
                RuleItem(
                    tr("10 & Ace", "10 ve As", "10 & Ass", "10 et As", "10 y As", "10 与 A"),
                    tr(
                        "10 reverses direction • Ace skips the next seat.",
                        "10 oyun yönünü tersine çevirir • As sıradaki oyuncuyu atlar.",
                        "10 kehrt die Richtung um • Ass überspringt den nächsten Platz.",
                        "10 inverse le sens • L'As passe le tour du joueur suivant.",
                        "El 10 invierte el sentido • El As salta al siguiente jugador.",
                        "10 反转出牌方向 • A 跳过下家回合。"
                    )
                )
                RuleItem(
                    tr("TEK!", "TEK!", "TEK! (Letzte Karte)", "TEK !", "¡TEK!", "TEK！（报单）"),
                    tr(
                        "Arm TEK! when holding 2 cards before playing down to 1, or draw +2.",
                        "2 kartınız varken 1 karta düşmeden önce TEK! butonuna basın; unutursanız +2 ceza çekersiniz.",
                        "Aktiviere TEK! bei 2 Karten vor dem Ausspielen auf 1 Karte, sonst +2 Strafkarten.",
                        "Activez TEK ! avec 2 cartes avant de passer à 1, sinon piochez +2.",
                        "Activa TEK! con 2 cartas antes de quedarte con 1, o roba +2.",
                        "手剩 2 张牌准备出到剩 1 张前须点击 TEK！报单，否则罚摸 2 张。"
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary, contentColor = BgDeep),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("Got It", "Anladım", "Verstanden", "Compris", "Entendido", "明白了"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleItem(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, color = SkyPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(text = body, color = TextMuted, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
}

package com.tavla.game.ui.screens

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
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.tavla.game.bluetooth.DiscoveredBluetoothDevice
import com.tavla.game.model.LobbySeat
import com.tavla.game.model.SeatType
import com.tavla.game.ui.SessionUiState
import com.tavla.game.ui.components.TavlaCheckerDisc

private val BgDeep = Color(0xFF100809)
private val BgMid = Color(0xFF211012)
private val GlassCard = Color(0xFF2B1618)
private val GlassBorder = Color(0xFF472528)
private val AmberPrimary = Color(0xFFFB923C)
private val GoldWarm = Color(0xFFFBBF24)
private val TealAccent = Color(0xFF2DD4BF)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFFA8A29E)

@Composable
fun HomeScreen(
    state: SessionUiState,
    hasPermissions: Boolean,
    onPlayerNameChange: (String) -> Unit,
    onTargetScoreChange: (Int) -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onHostBluetoothBoard: () -> Unit,
    onJoinBluetoothBoard: () -> Unit,
    onStartSoloMatch: () -> Unit,
    onStartPassAndPlay: () -> Unit,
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
                    colors = listOf(AmberPrimary.copy(alpha = 0.14f), Color.Transparent),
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
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularIconBtn(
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
                        Icon(Icons.Rounded.Person, null, tint = AmberPrimary, modifier = Modifier.size(15.dp))
                        Text(
                            text = state.playerName.ifBlank { tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家") },
                            color = TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = tr("Edit Name", "Adı Düzenle", "Namen bearbeiten", "Modifier le nom", "Editar nombre", "编辑名称"),
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                CircularIconBtn(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = tr("Rules", "Kurallar", "Regeln", "Règles", "Reglas", "规则"),
                    onClick = onOpenRules
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            TavlaEntryArtwork(modifier = Modifier.size(120.dp))

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = tr("Tavla", "Tavla", "Tavla", "Tavla", "Tavla", "双陆棋"),
                color = TextWhite,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = tr(
                    "Traditional Backgammon",
                    "Geleneksel Türk Tavlası",
                    "Traditionelles Backgammon",
                    "Backgammon traditionnel",
                    "Backgammon tradicional",
                    "传统土耳其双陆棋"
                ),
                color = TextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Clean Segmented Match Length Pill
            Surface(
                shape = CircleShape,
                color = GlassCard,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(1, 3, 5).forEach { pts ->
                        val selected = state.targetMatchScore == pts
                        Surface(
                            onClick = { onTargetScoreChange(pts) },
                            shape = CircleShape,
                            color = if (selected) AmberPrimary else Color.Transparent
                        ) {
                            Text(
                                text = if (pts == 1) {
                                    tr("1 pt", "1 puan", "1 Pkt.", "1 pt", "1 pt", "1 分")
                                } else {
                                    tr("$pts pts", "$pts puan", "$pts Pkt.", "$pts pts", "$pts pts", "$pts 分")
                                },
                                color = if (selected) BgDeep else TextMuted,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Hero CTA: Play Solo
            TavlaHeroCta(
                title = tr("Play Solo", "Tek Başına Oyna", "Solo spielen", "Jouer en solo", "Jugar en solitario", "单人游戏"),
                subtitle = tr(
                    "Instant match vs Tavla AI",
                    "Yapay zekâya karşı hemen oyna",
                    "Sofortiges Spiel gegen Tavla-KI",
                    "Partie immédiate contre l'IA Tavla",
                    "Partida rápida contra la IA de Tavla",
                    "立即对战双陆棋 AI"
                ),
                onClick = onStartSoloMatch
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Bluetooth Bento
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TavlaModeTile(
                    title = tr("Host Board", "Tahta Kur", "Brett erstellen", "Héberger", "Crear tablero", "创建棋盘"),
                    subtitle = tr(
                        "Bluetooth • White",
                        "Bluetooth • Beyaz",
                        "Bluetooth • Weiß",
                        "Bluetooth • Blanc",
                        "Bluetooth • Blanco",
                        "蓝牙 • 执白"
                    ),
                    icon = Icons.Rounded.Bluetooth,
                    accent = GoldWarm,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onHostBluetoothBoard()
                    }
                )

                TavlaModeTile(
                    title = tr("Join Board", "Tahtaya Katıl", "Brett beitreten", "Rejoindre", "Unirse a tablero", "加入棋盘"),
                    subtitle = tr("Scan Nearby", "Yakındakileri Tara", "In der Nähe suchen", "Scanner à proximité", "Buscar cercanos", "扫描附近"),
                    icon = Icons.Rounded.BluetoothSearching,
                    accent = TealAccent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onJoinBluetoothBoard()
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Clean Pass & Play Card
            Surface(
                onClick = onStartPassAndPlay,
                shape = RoundedCornerShape(22.dp),
                color = GlassCard,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.07f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Group, null, tint = TextWhite, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(
                                text = tr("Pass & Play", "Cihazı Sırayla Geçir", "Pass & Play", "Passe et joue", "Pasar y jugar", "同机双人对战"),
                                color = TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "2 players on one device",
                                    "Tek cihazda 2 oyuncu",
                                    "2 Spieler auf einem Gerät",
                                    "2 joueurs sur un appareil",
                                    "2 jugadores en un dispositivo",
                                    "两人在同一设备上对战"
                                ),
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = AmberPrimary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = tr("2P", "2K", "2S", "2J", "2J", "双人"),
                            color = AmberPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showNameDialog) {
        TavlaNameDialog(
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
private fun TavlaEntryArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Ivory checker
        drawCircle(color = Color.Black.copy(alpha = 0.38f), radius = w * 0.22f, center = Offset(w * 0.34f, h * 0.62f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFD6C7A9)),
                center = Offset(w * 0.28f, h * 0.54f),
                radius = w * 0.26f
            ),
            radius = w * 0.22f,
            center = Offset(w * 0.32f, h * 0.58f)
        )
        drawCircle(
            color = Color(0xFFB5A17E),
            radius = w * 0.13f,
            center = Offset(w * 0.32f, h * 0.58f),
            style = Stroke(width = 2.5f)
        )

        // Obsidian checker
        drawCircle(color = Color.Black.copy(alpha = 0.42f), radius = w * 0.20f, center = Offset(w * 0.66f, h * 0.70f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF475569), Color(0xFF0F172A)),
                center = Offset(w * 0.60f, h * 0.62f),
                radius = w * 0.24f
            ),
            radius = w * 0.20f,
            center = Offset(w * 0.64f, h * 0.66f)
        )
        drawCircle(
            color = Color(0xFF64748B).copy(alpha = 0.5f),
            radius = w * 0.11f,
            center = Offset(w * 0.64f, h * 0.66f),
            style = Stroke(width = 2f)
        )

        // Floating angled die
        rotate(14f, pivot = Offset(w * 0.64f, h * 0.28f)) {
            val dieSize = w * 0.34f
            val left = w * 0.47f
            val top = h * 0.11f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(left + 3f, top + 5f),
                size = Size(dieSize, dieSize),
                cornerRadius = CornerRadius(20f, 20f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color.White, Color(0xFFE2E8F0))),
                topLeft = Offset(left, top),
                size = Size(dieSize, dieSize),
                cornerRadius = CornerRadius(20f, 20f)
            )
            val r = dieSize * 0.095f
            listOf(
                Offset(left + dieSize * 0.26f, top + dieSize * 0.26f),
                Offset(left + dieSize * 0.74f, top + dieSize * 0.26f),
                Offset(left + dieSize * 0.50f, top + dieSize * 0.50f),
                Offset(left + dieSize * 0.26f, top + dieSize * 0.74f),
                Offset(left + dieSize * 0.74f, top + dieSize * 0.74f)
            ).forEach { drawCircle(color = Color(0xFF0F172A), radius = r, center = it) }
        }
    }
}

@Composable
private fun CircularIconBtn(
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
private fun TavlaHeroCta(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tavlaCta"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AmberPrimary),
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
private fun TavlaModeTile(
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
private fun TavlaNameDialog(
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
                    text = tr("Player Name", "Oyuncu Adı", "Spielername", "Nom du joueur", "Nombre del jugador", "玩家名称"),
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
                        focusedBorderColor = AmberPrimary,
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
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = BgDeep),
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
    onTargetScoreChange: (Int) -> Unit,
    onMakeDiscoverable: () -> Unit,
    onStartMatch: () -> Unit,
    onCancel: () -> Unit
) {
    val friendJoined = state.lobbySeats.any { it.seatType == SeatType.BLUETOOTH_HUMAN }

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
                    CircularIconBtn(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("Close", "Kapat", "Schließen", "Fermer", "Cerrar", "关闭"),
                        onClick = onCancel
                    )

                    Text(
                        text = tr("Board Lobby", "Tahta Lobisi", "Brett-Lobby", "Salon du plateau", "Sala del tablero", "棋盘大厅"),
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
                                text = tr("Visible", "Görünür", "Sichtbar", "Visible", "Visible", "可见"),
                                color = TealAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Target Score Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GlassCard,
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(1, 3, 5).forEach { pts ->
                                val selected = state.targetMatchScore == pts
                                Surface(
                                    onClick = { onTargetScoreChange(pts) },
                                    shape = CircleShape,
                                    color = if (selected) AmberPrimary else Color.Transparent
                                ) {
                                    Text(
                                        text = if (pts == 1) {
                                            tr("1 pt", "1 puan", "1 Pkt.", "1 pt", "1 pt", "1 分")
                                        } else {
                                            tr("$pts pts", "$pts puan", "$pts Pkt.", "$pts pts", "$pts pts", "$pts 分")
                                        },
                                        color = if (selected) BgDeep else TextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                state.lobbySeats.forEach { seat ->
                    LobbySeatCard(seat = seat, isMe = seat.seatIndex == 0)
                }
            }

            Button(
                onClick = onStartMatch,
                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = BgDeep),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (friendJoined) {
                        tr(
                            "Start Bluetooth Match",
                            "Bluetooth Maçını Başlat",
                            "Bluetooth-Match starten",
                            "Lancer la partie Bluetooth",
                            "Iniciar partida Bluetooth",
                            "开始蓝牙对战"
                        )
                    } else {
                        tr(
                            "Start vs AI Bot",
                            "Yapay Zekâya Karşı Başlat",
                            "Gegen KI-Bot starten",
                            "Lancer contre le bot IA",
                            "Iniciar contra Bot IA",
                            "开始对战 AI"
                        )
                    },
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
                CircularIconBtn(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                    onClick = onCancel
                )

                val host = state.connectedHostName
                Text(
                    text = if (host != null) {
                        tr(
                            "$host's Board",
                            "$host Tahtası",
                            "Brett von $host",
                            "Plateau de $host",
                            "Tablero de $host",
                            "$host 的棋盘"
                        )
                    } else {
                        tr("Nearby Boards", "Yakındaki Tahtalar", "Bretter in der Nähe", "Plateaux à proximité", "Tableros cercanos", "附近的棋盘")
                    },
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (state.connectedHostName == null) {
                    IconButton(onClick = onRescan) {
                        if (state.isScanningDevices) {
                            CircularProgressIndicator(color = AmberPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = tr("Rescan", "Yeniden Tara", "Neu suchen", "Actualiser", "Volver a buscar", "重新扫描"),
                                tint = AmberPrimary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }

            if (state.connectedHostName != null) {
                state.lobbySeats.forEach { seat ->
                    LobbySeatCard(seat = seat, isMe = seat.seatIndex == state.assignedSeat)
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
                        CircularProgressIndicator(color = AmberPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Text(
                            text = tr(
                                "Waiting for host to start…",
                                "Masa sahibinin başlatması bekleniyor…",
                                "Warten auf Start durch den Host…",
                                "En attente du lancement par l'hôte…",
                                "Esperando a que el anfitrión inicie…",
                                "等待房主开始…"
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
                        border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = AmberPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                            Text(
                                text = tr("Connecting…", "Bağlanıyor…", "Verbinde…", "Connexion…", "Conectando…", "连接中…"),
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
                                            "Suche nach Geräten in der Nähe…",
                                            "Recherche d'appareils à proximité…",
                                            "Buscando dispositivos cercanos…",
                                            "正在扫描附近设备…"
                                        )
                                    } else {
                                        tr(
                                            "No boards found yet",
                                            "Henüz tahta bulunamadı",
                                            "Noch keine Bretter gefunden",
                                            "Aucun plateau trouvé pour l'instant",
                                            "Aún no se encontraron tableros",
                                            "暂未发现棋盘"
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
                                border = BorderStroke(1.dp, if (device.isPaired) AmberPrimary.copy(alpha = 0.4f) else GlassBorder),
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
                                                    tr("Paired", "Eşleşmiş", "Gekoppelt", "Associé", "Vinculado", "已配对")
                                                } else {
                                                    tr("Nearby", "Yakında", "In der Nähe", "À proximité", "Cercano", "附近")
                                                },
                                                color = TextMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Surface(shape = CircleShape, color = AmberPrimary.copy(alpha = 0.16f)) {
                                        Text(
                                            text = tr("Join", "Katıl", "Beitreten", "Rejoindre", "Unirse", "加入"),
                                            color = AmberPrimary,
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
private fun LobbySeatCard(seat: LobbySeat, isMe: Boolean) {
    val badge = when (seat.seatType) {
        SeatType.HOST_HUMAN -> tr("Host", "Kurucu", "Host", "Hôte", "Anfitrión", "房主")
        SeatType.LOCAL_HUMAN -> tr("Local", "Yerel", "Lokal", "Local", "Local", "本地")
        SeatType.BLUETOOTH_HUMAN -> tr("Connected", "Bağlı", "Verbunden", "Connecté", "Conectado", "已连接")
        SeatType.BOT -> tr("AI Bot", "Yapay Zekâ", "KI-Bot", "Bot IA", "Bot IA", "AI 机器人")
    }
    val youSuffix = if (isMe) tr(" (You)", " (Sen)", " (Du)", " (Vous)", " (Tú)", " (你)") else ""
    val badgeColor = when (seat.seatType) {
        SeatType.HOST_HUMAN, SeatType.LOCAL_HUMAN -> AmberPrimary
        SeatType.BLUETOOTH_HUMAN -> TealAccent
        SeatType.BOT -> TextMuted
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, if (isMe) AmberPrimary.copy(alpha = 0.6f) else GlassBorder),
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
                TavlaCheckerDisc(
                    color = seat.color,
                    size = 30.dp,
                    highlightRing = isMe
                )
                Column {
                    Text(
                        text = seat.name + youSuffix,
                        color = TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = seat.color.uiLabel(),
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
                    text = tr(
                        "How to Play Tavla",
                        "Tavla Nasıl Oynanır",
                        "So spielt man Tavla",
                        "Comment jouer au Tavla",
                        "Cómo jugar al Tavla",
                        "双陆棋玩法规则"
                    ),
                    color = TextWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                RuleItem(
                    title = tr("Objective", "Amaç", "Ziel", "Objectif", "Objetivo", "游戏目标"),
                    body = tr(
                        "Bring all 15 checkers into your home quadrant and bear them off first.",
                        "15 pulunuzun tamamını kendi ev bölgenize toplayıp tahtadan ilk çıkaran olun.",
                        "Bringe alle 15 Steine in dein Heimfeld und trage sie als Erster ab.",
                        "Amenez vos 15 pions dans votre jan intérieur et sortez-les tous en premier.",
                        "Lleva tus 15 fichas a tu cuadrante de casa y sácalas todas primero.",
                        "率先将全部 15 颗棋子移入己方内盘并全部收完即可获胜。"
                    )
                )
                RuleItem(
                    title = tr("Rolling & Doubles", "Zar ve Çiftler", "Würfeln & Pasch", "Dés et doubles", "Dados y dobles", "掷骰与双骰"),
                    body = tr(
                        "Roll two dice each turn. Doubles grant 4 moves of that value.",
                        "Her tur iki zar atılır. Çift gelen zar o değerde 4 hamle hakkı verir.",
                        "Würfle jeden Zug mit zwei Würfeln. Ein Pasch gibt 4 Züge mit diesem Wert.",
                        "Lancez deux dés à chaque tour. Un double donne 4 déplacements de cette valeur.",
                        "Tira dos dados por turno. Los dobles otorgan 4 movimientos de ese valor.",
                        "每回合掷两颗骰子；掷出双骰（点数相同）可按该点数走 4 步。"
                    )
                )
                RuleItem(
                    title = tr("Gates & Hitting", "Kapı Alma ve Kırma", "Blockaden & Schlagen", "Portes et prises", "Puertas y capturas", "占点与击棋"),
                    body = tr(
                        "2+ checkers block opponents. Landing on a single checker sends it to the center Bar.",
                        "Aynı hanedeki 2+ pul rakibi engeller (kapı). Tek duran rakip pulun üstüne gelmek onu kırıp ortaya gönderir.",
                        "2+ Steine blockieren den Gegner. Landest du auf einem einzelnen Stein, kommt er auf die Bar.",
                        "2+ pions bloquent l'adversaire. Atterrir sur un pion isolé l'envoie sur la barre centrale.",
                        "2+ fichas bloquean al rival. Caer sobre una ficha solitaria la envía a la barra central.",
                        "同一位置有 2 颗及以上己方棋子即可封锁对手；落在对手单颗棋子上可将其击中并送回中央栏。"
                    )
                )
                RuleItem(
                    title = tr("Mars Scoring", "Mars Puanlaması", "Mars-Wertung", "Points et Mars", "Puntuación Mars", "计分规则"),
                    body = tr(
                        "1 pt normal win • 2 pts Mars (opponent bore off 0) • 3 pts Backgammon.",
                        "Normal galibiyet 1 puan • Mars (rakip 0 pul topladıysa) 2 puan • Kapalı Mars 3 puan.",
                        "1 Pkt. normaler Sieg • 2 Pkt. Mars (Gegner 0 Steine abgetragen) • 3 Pkt. Backgammon.",
                        "1 pt victoire normale • 2 pts Mars (adversaire à 0 pion sorti) • 3 pts Backgammon.",
                        "1 pt victoria normal • 2 pts Mars (rival sacó 0 fichas) • 3 pts Backgammon.",
                        "普通获胜 1 分 • 完胜 Mars（对手未收任何棋子）2 分 • 大完胜 Backgammon 3 分。"
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = BgDeep),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr("Got It", "Anladım", "Verstanden", "Compris", "Entendido", "明白了"),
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
        Text(text = title, color = AmberPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(text = body, color = TextMuted, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
}

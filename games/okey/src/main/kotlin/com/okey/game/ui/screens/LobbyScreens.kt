package com.okey.game.ui.screens

import android.app.Activity
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import com.okey.game.bluetooth.DiscoveredBluetoothDevice
import com.okey.game.model.LobbySeat
import com.okey.game.model.SeatType
import com.okey.game.ui.SessionUiState

private val BgDeep = Color(0xFF071310)
private val BgMid = Color(0xFF0D241D)
private val GlassCard = Color(0xFF132D24)
private val GlassBorder = Color(0xFF234E3F)
private val GoldPrimary = Color(0xFFFBBF24)
private val EmeraldBright = Color(0xFF34D399)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun HomeScreen(
    state: SessionUiState,
    hasPermissions: Boolean,
    onPlayerNameChange: (String) -> Unit,
    onTargetScoreChange: (Int) -> Unit,
    onPassAndPlayCountChange: (Int) -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onHostBluetoothTable: () -> Unit,
    onJoinBluetoothTable: () -> Unit,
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
        // Subtle radial spotlight behind artwork
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EmeraldBright.copy(alpha = 0.12f), Color.Transparent),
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
                CircularGlassIconButton(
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
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = state.playerName.ifBlank { tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家") },
                            color = TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = tr("Edit Name", "Adı Düzenle", "Namen bearbeiten", "Modifier le nom", "Editar nombre", "编辑名称"),
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                CircularGlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = tr("Rules", "Kurallar", "Regeln", "Règles", "Reglas", "规则"),
                    onClick = onOpenRules
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Hero Artwork + Clean Title
            OkeyEntryArtwork(modifier = Modifier.size(120.dp))

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = tr("Okey", "Okey", "Okey", "Okey", "Okey", "Okey"),
                color = TextWhite,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = tr(
                    "Classic 4-Seat Tile Rummy",
                    "Klasik 4 Kişilik Taş Oyunu",
                    "Klassisches Türkisches Rommé für 4 Spieler",
                    "Rami de tuiles classique à 4 joueurs",
                    "Rummy clásico de fichas para 4 jugadores",
                    "经典四人土耳其拉密牌"
                ),
                color = TextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Clean Segmented Score Pill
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
                    listOf(10, 20, 30).forEach { pts ->
                        val selected = state.targetStartingScore == pts
                        Surface(
                            onClick = { onTargetScoreChange(pts) },
                            shape = CircleShape,
                            color = if (selected) GoldPrimary else Color.Transparent
                        ) {
                            Text(
                                text = tr(
                                    "$pts pts",
                                    "$pts puan",
                                    "$pts Pkt.",
                                    "$pts pts",
                                    "$pts pts",
                                    "$pts 分"
                                ),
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

            // Primary Hero Action: Play Solo
            PrimaryHeroActionCard(
                title = tr("Play Solo", "Tek Başına Oyna", "Solo spielen", "Jouer en solo", "Jugar en solitario", "单人游戏"),
                subtitle = tr(
                    "Instant match vs 3 AI opponents",
                    "3 yapay zekâ rakibe karşı hemen oyna",
                    "Sofortiges Spiel gegen 3 KI-Gegner",
                    "Partie immédiate contre 3 IA",
                    "Partida rápida contra 3 rivales IA",
                    "立即对战 3 名 AI 对手"
                ),
                accent = GoldPrimary,
                onClick = onStartSoloMatch
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Bluetooth Multiplayer Bento
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModeTileCard(
                    title = tr("Host Table", "Masa Kur", "Tisch erstellen", "Héberger", "Crear mesa", "创建牌桌"),
                    subtitle = tr(
                        "Bluetooth • 2–4P",
                        "Bluetooth • 2–4K",
                        "Bluetooth • 2–4S",
                        "Bluetooth • 2–4J",
                        "Bluetooth • 2–4J",
                        "蓝牙 • 2–4人"
                    ),
                    icon = Icons.Rounded.Bluetooth,
                    accent = EmeraldBright,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onHostBluetoothTable()
                    }
                )

                ModeTileCard(
                    title = tr("Join Table", "Masaya Katıl", "Tisch beitreten", "Rejoindre", "Unirse a mesa", "加入牌桌"),
                    subtitle = tr("Scan Nearby", "Yakındakileri Tara", "In der Nähe suchen", "Scanner à proximité", "Buscar cercanos", "扫描附近"),
                    icon = Icons.Rounded.BluetoothSearching,
                    accent = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onJoinBluetoothTable()
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact Pass & Play Card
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
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = TextWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = tr("Pass & Play", "Cihazı Sırayla Geçir", "Pass & Play", "Passe et joue", "Pasar y jugar", "同机轮流玩"),
                                color = TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr("Share one device", "Tek cihazda oynayın", "Ein Gerät teilen", "Partager un appareil", "Compartir un dispositivo", "共用一台设备"),
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 3, 4).forEach { count ->
                            val selected = state.passAndPlayCount == count
                            Surface(
                                onClick = { onPassAndPlayCountChange(count) },
                                shape = CircleShape,
                                color = if (selected) GoldPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) GoldPrimary else Color.Transparent
                                )
                            ) {
                                Text(
                                    text = tr("${count}P", "${count}K", "${count}S", "${count}J", "${count}J", "${count}人"),
                                    color = if (selected) GoldPrimary else TextMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showNameDialog) {
        EditNameDialog(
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
private fun OkeyEntryArtwork(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left tile (Blue 12)
        rotate(-12f, pivot = Offset(w * 0.36f, h * 0.56f)) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.15f, h * 0.17f),
                size = Size(w * 0.42f, h * 0.64f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFEAE0C8))),
                topLeft = Offset(w * 0.13f, h * 0.14f),
                size = Size(w * 0.42f, h * 0.64f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            val t1 = measurer.measure(
                "12",
                TextStyle(color = Color(0xFF0284C7), fontSize = 20.sp, fontWeight = FontWeight.Black)
            )
            drawText(t1, topLeft = Offset(w * 0.34f - t1.size.width / 2f, h * 0.23f))
            drawCircle(color = Color(0xFF0284C7), radius = w * 0.04f, center = Offset(w * 0.34f, h * 0.60f))
        }

        // Right tile (Crimson 13)
        rotate(9f, pivot = Offset(w * 0.64f, h * 0.56f)) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.42f),
                topLeft = Offset(w * 0.45f, h * 0.19f),
                size = Size(w * 0.44f, h * 0.66f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFEDE3CA))),
                topLeft = Offset(w * 0.43f, h * 0.16f),
                size = Size(w * 0.44f, h * 0.66f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            val t2 = measurer.measure(
                "13",
                TextStyle(color = Color(0xFFE11D48), fontSize = 22.sp, fontWeight = FontWeight.Black)
            )
            drawText(t2, topLeft = Offset(w * 0.65f - t2.size.width / 2f, h * 0.25f))
            drawCircle(color = Color(0xFFE11D48), radius = w * 0.044f, center = Offset(w * 0.65f, h * 0.63f))
        }
    }
}

@Composable
private fun CircularGlassIconButton(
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
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = TextWhite,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PrimaryHeroActionCard(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "heroBtn"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = accent),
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
                Text(
                    text = title,
                    color = BgDeep,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = subtitle,
                    color = BgDeep.copy(alpha = 0.72f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(BgDeep.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = BgDeep,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeTileCard(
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
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    color = TextWhite,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun EditNameDialog(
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
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = GlassBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(tr("Cancel", "İptal", "Abbrechen", "Annuler", "Cancelar", "取消"), color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(draft.trim().ifBlank { defaultPlayerName }) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = BgDeep
                        ),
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
    isHost: Boolean,
    onMakeDiscoverable: () -> Unit,
    onStartMatch: () -> Unit,
    onLeave: () -> Unit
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
                CircularGlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Leave", "Ayrıl", "Verlassen", "Quitter", "Salir", "离开"),
                    onClick = onLeave
                )

                val hostFallback = tr("Host", "Masa Sahibi", "Host", "Hôte", "Anfitrión", "房主")
                val hostDisplay = state.connectedHostName ?: hostFallback
                Text(
                    text = if (isHost) {
                        tr("Table Lobby", "Masa Lobisi", "Tisch-Lobby", "Salon de la table", "Sala de la mesa", "牌桌大厅")
                    } else {
                        tr(
                            "$hostDisplay's Table",
                            "$hostDisplay Masası",
                            "Tisch von $hostDisplay",
                            "Table de $hostDisplay",
                            "Mesa de $hostDisplay",
                            "$hostDisplay 的牌桌"
                        )
                    },
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (isHost) {
                    Surface(
                        onClick = onMakeDiscoverable,
                        shape = CircleShape,
                        color = EmeraldBright.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = tr("Visible", "Görünür", "Sichtbar", "Visible", "Visible", "可见"),
                                color = EmeraldBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.lobbySeats.forEach { seat ->
                    SeatLobbyCard(
                        seat = seat,
                        isYou = seat.seatIndex == state.assignedSeat
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (isHost) {
                val pts = state.targetStartingScore
                Button(
                    onClick = onStartMatch,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = BgDeep),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(
                            "Start Match ($pts pts)",
                            "Maçı Başlat ($pts puan)",
                            "Spiel starten ($pts Pkt.)",
                            "Lancer la partie ($pts pts)",
                            "Iniciar partida ($pts pts)",
                            "开始对局 ($pts 分)"
                        ),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else {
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
                        CircularProgressIndicator(
                            color = GoldPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = tr(
                                "Waiting for host to deal…",
                                "Masa sahibinin dağıtması bekleniyor…",
                                "Warten auf den Host…",
                                "En attente de la donne de l'hôte…",
                                "Esperando a que el anfitrión reparta…",
                                "等待房主发牌…"
                            ),
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatLobbyCard(
    seat: LobbySeat,
    isYou: Boolean
) {
    val accent = when (seat.type) {
        SeatType.HUMAN_HOST -> GoldPrimary
        SeatType.HUMAN_CLIENT -> EmeraldBright
        SeatType.BOT -> TextMuted
    }
    val icon = when (seat.type) {
        SeatType.HUMAN_HOST -> Icons.Rounded.Person
        SeatType.HUMAN_CLIENT -> Icons.Rounded.Bluetooth
        SeatType.BOT -> Icons.Rounded.SmartToy
    }
    val roleLabel = when (seat.type) {
        SeatType.HUMAN_HOST -> tr("Host", "Kurucu", "Host", "Hôte", "Anfitrión", "房主")
        SeatType.HUMAN_CLIENT -> tr("Connected", "Bağlı", "Verbunden", "Connecté", "Conectado", "已连接")
        SeatType.BOT -> tr("AI Bot", "Yapay Zekâ", "KI-Bot", "Bot IA", "Bot IA", "AI 机器人")
    }
    val youSuffix = if (isYou) tr(" (You)", " (Sen)", " (Du)", " (Vous)", " (Tú)", " (你)") else ""
    val seatNum = seat.seatIndex + 1

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, if (isYou) GoldPrimary.copy(alpha = 0.6f) else GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = seat.name + youSuffix,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = tr(
                            "Seat $seatNum",
                            "Koltuk $seatNum",
                            "Platz $seatNum",
                            "Siège $seatNum",
                            "Asiento $seatNum",
                            "座位 $seatNum"
                        ),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = roleLabel,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun JoinLobbyScreen(
    state: SessionUiState,
    onRescan: () -> Unit,
    onSelectDevice: (DiscoveredBluetoothDevice) -> Unit,
    onBack: () -> Unit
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
                CircularGlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                    onClick = onBack
                )

                Text(
                    text = tr("Nearby Tables", "Yakındaki Masalar", "Tische in der Nähe", "Tables à proximité", "Mesas cercanas", "附近的牌桌"),
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                IconButton(onClick = onRescan) {
                    if (state.isScanningDevices) {
                        CircularProgressIndicator(
                            color = GoldPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = tr("Rescan", "Yeniden Tara", "Neu suchen", "Actualiser", "Volver a buscar", "重新扫描"),
                            tint = GoldPrimary
                        )
                    }
                }
            }

            if (state.isConnectingClient) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GlassCard,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = GoldPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = tr("Connecting…", "Bağlanıyor…", "Verbinde…", "Connexion…", "Conectando…", "连接中…"),
                            color = TextWhite,
                            fontWeight = FontWeight.Medium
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
                            Icon(
                                imageVector = Icons.Rounded.Radar,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(40.dp)
                            )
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
                                        "No hosts found yet",
                                        "Henüz masa bulunamadı",
                                        "Noch keine Tische gefunden",
                                        "Aucun hôte trouvé pour l'instant",
                                        "Aún no se encontraron mesas",
                                        "暂未发现房主"
                                    )
                                },
                                color = TextMuted,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                items(state.discoveredDevices, key = { it.address }) { dev ->
                    Surface(
                        onClick = { if (!state.isConnectingClient) onSelectDevice(dev) },
                        shape = RoundedCornerShape(18.dp),
                        color = GlassCard,
                        border = BorderStroke(1.dp, if (dev.isPaired) GoldPrimary.copy(alpha = 0.4f) else GlassBorder),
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
                                        .background(EmeraldBright.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        tint = EmeraldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(dev.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        text = if (dev.isPaired) {
                                            tr("Paired", "Eşleşmiş", "Gekoppelt", "Associé", "Vinculado", "已配对")
                                        } else {
                                            tr("Nearby", "Yakında", "In der Nähe", "À proximité", "Cercano", "附近")
                                        },
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = GoldPrimary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = tr("Join", "Katıl", "Beitreten", "Rejoindre", "Unirse", "加入"),
                                    color = GoldPrimary,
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
                        "How to Play Okey",
                        "Okey Nasıl Oynanır",
                        "So spielt man Okey",
                        "Comment jouer à l'Okey",
                        "Cómo jugar al Okey",
                        "Okey 玩法规则"
                    ),
                    color = TextWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                OkeyRuleRow(
                    title = tr("106 Tiles", "106 Taş", "106 Spielsteine", "106 tuiles", "106 fichas", "106 张牌"),
                    desc = tr(
                        "4 colors (1–13, two of each) plus 2 False Jokers.",
                        "4 renk (1–13 arası ikişer adet) ve 2 Sahte Okey.",
                        "4 Farben (1–13, jeweils doppelt) plus 2 Falsche Joker.",
                        "4 couleurs (1 à 13 en double) plus 2 faux jokers.",
                        "4 colores (1–13, dos de cada uno) más 2 comodines falsos.",
                        "4 种颜色（1–13 各两张）外加 2 张假百搭。"
                    )
                )
                OkeyRuleRow(
                    title = tr("Okey Joker", "Okey (Joker)", "Okey-Joker", "Joker Okey", "Comodín Okey", "百搭牌 (Okey)"),
                    desc = tr(
                        "One rank above the face-up Indicator tile acts as the wild Joker.",
                        "Açık Gösterge taşının bir üst sayısı gerçek Okey (joker) taşıdır.",
                        "Der Stein eins über dem offenen Anzeigerstein ist der wilde Joker.",
                        "La tuile d'un rang supérieur à l'indicateur visible sert de joker.",
                        "Un número por encima de la ficha indicadora boca arriba actúa como comodín.",
                        "翻开的指示牌同色加一即为本局万能百搭牌（13 的下一张为 1）。"
                    )
                )
                OkeyRuleRow(
                    title = tr("Your Turn", "Sıra Sende", "Dein Zug", "Votre tour", "Tu turno", "出牌回合"),
                    desc = tr(
                        "Draw 1 tile from the center deck or left discard, then discard 1 tile.",
                        "Ortadan veya soldaki oyuncunun attığı taştan 1 taş çekip 1 taş atın.",
                        "Ziehe 1 Stein vom Stapel oder linken Ablagestapel und lege dann 1 Stein ab.",
                        "Piochez 1 tuile au centre ou dans la défausse de gauche, puis défaussez 1 tuile.",
                        "Roba 1 ficha del mazo central o del descarte izquierdo, y luego descarta 1 ficha.",
                        "从中央牌堆或上家弃牌摸 1 张牌，然后打出 1 张牌。"
                    )
                )
                OkeyRuleRow(
                    title = tr("Winning", "Eli Bitirme", "Gewinnen", "Gagner la manche", "Cómo ganar", "胡牌条件"),
                    desc = tr(
                        "Arrange 14 tiles into valid runs (3+ consecutive same color) or sets (3–4 colors of same number) or 7 pairs, then finish with your 15th tile.",
                        "14 taşı geçerli seri (aynı renkten ardışık en az 3 taş), per (farklı renklerden aynı sayılı 3–4 taş) veya 7 çift yapıp 15. taşı atarak bitin.",
                        "Ordne 14 Steine in gültige Reihen (3+ aufeinanderfolgende gleicher Farbe), Gruppen (3–4 Farben derselben Zahl) oder 7 Paare und beende mit dem 15. Stein.",
                        "Organisez 14 tuiles en suites (3+ consécutives de même couleur), brelans/carrés (3–4 couleurs du même chiffre) ou 7 paires, puis finissez avec la 15e tuile.",
                        "Ordena 14 fichas en escaleras (3+ consecutivas del mismo color), grupos (3–4 colores del mismo número) o 7 parejas, y cierra descartando la 15.ª ficha.",
                        "将 14 张牌组成顺子（同色连续 3 张以上）、刻子（同数字不同色 3–4 张）或 7 对，再打出第 15 张牌即可获胜。"
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = BgDeep),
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
private fun OkeyRuleRow(title: String, desc: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(desc, color = TextMuted, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
}

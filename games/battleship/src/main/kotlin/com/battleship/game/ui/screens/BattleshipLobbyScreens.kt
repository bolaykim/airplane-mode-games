package com.battleship.game.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsBoat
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.battleship.game.bluetooth.DiscoveredBluetoothDevice
import com.battleship.game.model.NavalGridPreset
import com.battleship.game.model.NavalLobbySeat
import com.battleship.game.model.NavalSeatType
import com.battleship.game.model.uiNavalBotName
import com.battleship.game.ui.BattleshipSessionState

private val BgDeep = Color(0xFF040A12)
private val BgMid = Color(0xFF0A1B2E)
private val GlassCard = Color(0xFF10263F)
private val GlassBorder = Color(0xFF1E3F66)
private val CyanPrimary = Color(0xFF22D3EE)
private val EmeraldSonar = Color(0xFF34D399)
private val CoralStrike = Color(0xFFF43F5E)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun BattleshipHomeScreen(
    state: BattleshipSessionState,
    hasPermissions: Boolean,
    onPlayerNameChange: (String) -> Unit,
    onPresetChange: (NavalGridPreset) -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onStartSolo: () -> Unit,
    onHostBluetooth: () -> Unit,
    onJoinBluetooth: () -> Unit,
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
                    colors = listOf(CyanPrimary.copy(alpha = 0.14f), Color.Transparent),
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
                NavalIconBtn(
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
                        Icon(Icons.Rounded.Person, null, tint = CyanPrimary, modifier = Modifier.size(15.dp))
                        Text(
                            text = state.playerName.ifBlank {
                                tr("Commander", "Komutan", "Kommandant", "Commandant", "Comandante", "指挥官")
                            },
                            color = TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(Icons.Rounded.Edit, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                    }
                }

                NavalIconBtn(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = tr("Rules", "Kurallar", "Regeln", "Règles", "Reglas", "规则"),
                    onClick = onOpenRules
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            BattleshipEntryArtwork(modifier = Modifier.size(122.dp))

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = tr(
                    "Battleship",
                    "Amiral Battı",
                    "Schiffe Versenken",
                    "Bataille Navale",
                    "Batalla Naval",
                    "海战棋"
                ),
                color = TextWhite,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = tr(
                    "Amiral Battı • Naval Radar Duel",
                    "Taktiksel Deniz Radarı Düellosu",
                    "Taktisches Marine-Radarduell",
                    "Duel radar naval tactique",
                    "Duelo táctico de radar naval",
                    "战术海战雷达对决"
                ),
                color = TextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Clean Segmented Ocean Grid Pill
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
                    NavalGridPreset.entries.forEach { p ->
                        val selected = state.preset == p
                        Surface(
                            onClick = { onPresetChange(p) },
                            shape = CircleShape,
                            color = if (selected) CyanPrimary else Color.Transparent
                        ) {
                            Text(
                                text = p.uiLabel(),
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

            // Primary Hero CTA: Solo vs Naval AI
            NavalHeroCta(
                title = tr("Play Solo", "Tek Başına Oyna", "Solo spielen", "Jouer en solo", "Jugar solo", "单人模式"),
                subtitle = tr(
                    "Instant duel vs Hunt-Target Naval AI",
                    "Avcı Deniz YZ'ye karşı anında düello",
                    "Sofortduell gegen Jagd-Ziel-Marine-KI",
                    "Duel instantané contre l'IA Navale",
                    "Duelo instantáneo contra la IA Naval",
                    "立即对战智能猎杀海战 AI"
                ),
                onClick = onStartSolo
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Bluetooth Bento
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NavalModeTile(
                    title = tr("Host Fleet", "Filo Kur", "Flotte hosten", "Héberger une flotte", "Crear flota", "创建舰队"),
                    subtitle = tr("Bluetooth • 2P", "Bluetooth • 2K", "Bluetooth • 2S", "Bluetooth • 2J", "Bluetooth • 2J", "蓝牙 • 双人"),
                    icon = Icons.Rounded.Bluetooth,
                    accent = EmeraldSonar,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onHostBluetooth()
                    }
                )

                NavalModeTile(
                    title = tr("Join Fleet", "Filoya Katıl", "Flotte beitreten", "Rejoindre une flotte", "Unirse a flota", "加入舰队"),
                    subtitle = tr("Scan Nearby", "Yakındakileri Tara", "In der Nähe suchen", "Scanner à proximité", "Buscar cercanos", "扫描附近"),
                    icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                    accent = CoralStrike,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onJoinBluetooth()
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                text = tr(
                                    "Pass & Play",
                                    "Aynı Cihazda Oyna",
                                    "Pass & Play",
                                    "Passe et Joue",
                                    "Pasa y Juega",
                                    "同机双人"
                                ),
                                color = TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Secret fleet setup on one device",
                                    "Tek cihazda gizli filo kurulumu",
                                    "Geheime Flottenaufstellung auf einem Gerät",
                                    "Placement secret sur un seul appareil",
                                    "Despliegue secreto en un dispositivo",
                                    "同一设备秘密部署舰队"
                                ),
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = CyanPrimary.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.DirectionsBoat, null, tint = CyanPrimary, modifier = Modifier.size(12.dp))
                            Text(
                                text = tr("2P", "2K", "2S", "2J", "2J", "双人"),
                                color = CyanPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showNameDialog) {
        NavalNameDialog(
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
private fun BattleshipEntryArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val maxR = w * 0.43f

        drawCircle(color = CyanPrimary.copy(alpha = 0.12f), radius = maxR, center = center)
        drawCircle(color = CyanPrimary.copy(alpha = 0.45f), radius = maxR, center = center, style = Stroke(width = 2.2f))
        drawCircle(color = CyanPrimary.copy(alpha = 0.25f), radius = maxR * 0.62f, center = center, style = Stroke(width = 1.6f))

        drawLine(
            color = CyanPrimary.copy(alpha = 0.22f),
            start = Offset(center.x - maxR, center.y),
            end = Offset(center.x + maxR, center.y),
            strokeWidth = 1.5f
        )
        drawLine(
            color = CyanPrimary.copy(alpha = 0.22f),
            start = Offset(center.x, center.y - maxR),
            end = Offset(center.x, center.y + maxR),
            strokeWidth = 1.5f
        )

        rotate(-28f, pivot = center) {
            val hull = Path().apply {
                moveTo(w * 0.18f, h * 0.50f)
                lineTo(w * 0.29f, h * 0.40f)
                lineTo(w * 0.72f, h * 0.40f)
                lineTo(w * 0.84f, h * 0.50f)
                lineTo(w * 0.72f, h * 0.60f)
                lineTo(w * 0.29f, h * 0.60f)
                close()
            }
            drawPath(hull, color = Color(0xFF94A3B8))
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(w * 0.39f, h * 0.44f),
                size = Size(w * 0.24f, h * 0.12f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }

        drawCircle(color = CoralStrike.copy(alpha = 0.32f), radius = w * 0.11f, center = Offset(w * 0.64f, h * 0.37f))
        drawCircle(color = CoralStrike, radius = w * 0.05f, center = Offset(w * 0.64f, h * 0.37f))
    }
}

@Composable
private fun NavalIconBtn(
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
private fun NavalHeroCta(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "navalCta"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CyanPrimary),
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
private fun NavalModeTile(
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
private fun NavalNameDialog(
    currentName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(currentName) }
    val defaultCommander = tr("Commander", "Komutan", "Kommandant", "Commandant", "Comandante", "指挥官")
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
                    tr(
                        "Commander Name",
                        "Komutan Adı",
                        "Kommandantenname",
                        "Nom du commandant",
                        "Nombre del comandante",
                        "指挥官名称"
                    ),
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
                        focusedBorderColor = CyanPrimary,
                        unfocusedBorderColor = GlassBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(tr("Cancel", "İptal", "Abbrechen", "Annuler", "Cancelar", "取消"), color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(draft.trim().ifBlank { defaultCommander }) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = BgDeep),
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
fun BattleshipHostLobbyScreen(
    state: BattleshipSessionState,
    onPresetChange: (NavalGridPreset) -> Unit,
    onMakeDiscoverable: () -> Unit,
    onStartMatch: () -> Unit,
    onCancel: () -> Unit
) {
    val friendJoined = state.lobbySeats.any { it.seatType == NavalSeatType.BLUETOOTH_HUMAN }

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
                    NavalIconBtn(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("Close", "Kapat", "Schließen", "Fermer", "Cerrar", "关闭"),
                        onClick = onCancel
                    )

                    Text(
                        tr("Fleet Lobby", "Filo Lobisi", "Flotten-Lobby", "Salon de flotte", "Sala de flota", "舰队大厅"),
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        onClick = onMakeDiscoverable,
                        shape = CircleShape,
                        color = EmeraldSonar.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, EmeraldSonar.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Visibility, null, tint = EmeraldSonar, modifier = Modifier.size(15.dp))
                            Text(
                                tr("Visible", "Görünür", "Sichtbar", "Visible", "Visible", "可见"),
                                color = EmeraldSonar,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Grid Size Pill
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Surface(
                        shape = CircleShape,
                        color = GlassCard,
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            NavalGridPreset.entries.forEach { p ->
                                val selected = state.preset == p
                                Surface(
                                    onClick = { onPresetChange(p) },
                                    shape = CircleShape,
                                    color = if (selected) CyanPrimary else Color.Transparent
                                ) {
                                    Text(
                                        text = p.uiLabel(),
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
                    NavalSeatCard(seat = seat, isMe = seat.seatIndex == 0)
                }
            }

            Button(
                onClick = onStartMatch,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = BgDeep),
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
                            "Deploy Fleets (Bluetooth)",
                            "Filoları Konuşlandır (Bluetooth)",
                            "Flotten aufstellen (Bluetooth)",
                            "Déployer les flottes (Bluetooth)",
                            "Desplegar flotas (Bluetooth)",
                            "部署舰队（蓝牙）"
                        )
                    } else {
                        tr(
                            "Deploy vs Naval AI",
                            "Deniz YZ'ye Karşı Konuşlandır",
                            "Gegen Marine-KI aufstellen",
                            "Déployer contre l'IA Navale",
                            "Desplegar contra IA Naval",
                            "部署对战海战 AI"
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
fun BattleshipJoinLobbyScreen(
    state: BattleshipSessionState,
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
                NavalIconBtn(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                    onClick = onCancel
                )

                val hostName = state.connectedHostName
                Text(
                    text = if (hostName != null) {
                        tr(
                            "$hostName's Sea",
                            "$hostName Denizi",
                            "See von $hostName",
                            "Mer de $hostName",
                            "Mar de $hostName",
                            "$hostName 的海域"
                        )
                    } else {
                        tr(
                            "Nearby Fleets",
                            "Yakındaki Filolar",
                            "Flotten in der Nähe",
                            "Flottes à proximité",
                            "Flotas cercanas",
                            "附近的舰队"
                        )
                    },
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (state.connectedHostName == null) {
                    IconButton(onClick = onRescan) {
                        if (state.isScanningDevices) {
                            CircularProgressIndicator(color = CyanPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = tr("Rescan", "Yeniden Tara", "Neu scannen", "Rescanner", "Reescanear", "重新扫描"),
                                tint = CyanPrimary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }

            if (state.connectedHostName != null) {
                state.lobbySeats.forEach { seat ->
                    NavalSeatCard(seat = seat, isMe = seat.seatIndex == state.assignedSeat)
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
                        CircularProgressIndicator(color = CyanPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Text(
                            tr(
                                "Waiting for host to open sea…",
                                "Kurucunun denizi açması bekleniyor…",
                                "Warten auf Start durch den Host…",
                                "En attente de l'ouverture par l'hôte…",
                                "Esperando a que el anfitrión inicie…",
                                "等待房主开启海域…"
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
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = CyanPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                            Text(
                                tr("Connecting…", "Bağlanıyor…", "Verbinden…", "Connexion…", "Conectando…", "连接中…"),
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
                                            "No fleets found yet",
                                            "Henüz filo bulunamadı",
                                            "Noch keine Flotten gefunden",
                                            "Aucune flotte trouvée pour l'instant",
                                            "Aún no se encontraron flotas",
                                            "暂未发现舰队"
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
                                border = BorderStroke(1.dp, if (device.isPaired) CyanPrimary.copy(alpha = 0.4f) else GlassBorder),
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
                                                .background(EmeraldSonar.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Bluetooth, null, tint = EmeraldSonar, modifier = Modifier.size(18.dp))
                                        }
                                        Column {
                                            Text(device.name, color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = if (device.isPaired) {
                                                    tr("Paired", "Eşleşmiş", "Gekoppelt", "Appairé", "Vinculado", "已配对")
                                                } else {
                                                    tr("Nearby", "Yakında", "In der Nähe", "À proximité", "Cercano", "附近")
                                                },
                                                color = TextMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Surface(shape = CircleShape, color = CyanPrimary.copy(alpha = 0.16f)) {
                                        Text(
                                            text = tr("Join", "Katıl", "Beitreten", "Rejoindre", "Unirse", "加入"),
                                            color = CyanPrimary,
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
private fun NavalSeatCard(seat: NavalLobbySeat, isMe: Boolean) {
    val teamColor = if (seat.seatIndex == 0) CyanPrimary else EmeraldSonar
    val badge = when (seat.seatType) {
        NavalSeatType.HOST_HUMAN -> tr("Host", "Kurucu", "Host", "Hôte", "Anfitrión", "房主")
        NavalSeatType.LOCAL_HUMAN -> tr("Local", "Yerel", "Lokal", "Local", "Local", "本地")
        NavalSeatType.BLUETOOTH_HUMAN -> tr("Connected", "Bağlı", "Verbunden", "Connecté", "Conectado", "已连接")
        NavalSeatType.BOT -> tr("AI Bot", "YZ Bot", "KI-Bot", "Bot IA", "Bot IA", "AI 机器人")
    }
    val icon = when (seat.seatType) {
        NavalSeatType.BOT -> Icons.Rounded.SmartToy
        else -> Icons.Rounded.DirectionsBoat
    }
    val seatDisplayName = if (seat.seatType == NavalSeatType.BOT) uiNavalBotName(seat.name) else seat.name
    val youSuffix = if (isMe) " " + tr("(You)", "(Sen)", "(Du)", "(Vous)", "(Tú)", "(你)") else ""
    val fleetNum = seat.seatIndex + 1

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, if (isMe) teamColor.copy(alpha = 0.6f) else GlassBorder),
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
                        .background(teamColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = teamColor, modifier = Modifier.size(19.dp))
                }
                Column {
                    Text(
                        text = seatDisplayName + youSuffix,
                        color = TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(
                            "Fleet $fleetNum",
                            "Filo $fleetNum",
                            "Flotte $fleetNum",
                            "Flotte $fleetNum",
                            "Flota $fleetNum",
                            "舰队 $fleetNum"
                        ),
                        color = teamColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = teamColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badge,
                    color = teamColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun BattleshipRulesDialog(onDismiss: () -> Unit) {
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
                        "How to Play Battleship",
                        "Amiral Battı Nasıl Oynanır?",
                        "So spielt man Schiffe Versenken",
                        "Comment jouer à la Bataille Navale",
                        "Cómo jugar a Batalla Naval",
                        "海战棋玩法说明"
                    ),
                    color = TextWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                NavalRuleRow(
                    tr("Deploy Fleet", "Filoyu Konuşlandır", "Flotte aufstellen", "Déployer la flotte", "Desplegar flota", "部署舰队"),
                    tr(
                        "Tap a ship to select or rotate it, tap water to reposition, or Shuffle.",
                        "Seçmek veya döndürmek için gemiye, taşımak için suya dokunun ya da Karıştır'ı kullanın.",
                        "Tippe auf ein Schiff zum Auswählen oder Drehen, auf Wasser zum Versetzen oder nutze Mischen.",
                        "Touchez un navire pour le sélectionner ou le pivoter, l'eau pour le déplacer, ou Mélanger.",
                        "Toca un barco para seleccionarlo o rotarlo, el agua para moverlo, o usa Mezclar.",
                        "点击舰船可选择或旋转，点击水域可移动位置，也可随机摆放。"
                    )
                )
                NavalRuleRow(
                    tr("Radar Strikes", "Radar Atışları", "Radar-Angriffe", "Frappes radar", "Ataques de radar", "雷达打击"),
                    tr(
                        "Tap un-targeted enemy coordinates to launch torpedoes.",
                        "Torpido fırlatmak için henüz vurulmamış düşman koordinatlarına dokunun.",
                        "Tippe auf unbeschossene feindliche Koordinaten, um Torpedos abzufeuern.",
                        "Touchez des coordonnées ennemies non ciblées pour lancer des torpilles.",
                        "Toca coordenadas enemigas no atacadas para lanzar torpedos.",
                        "点击未攻击过的敌方坐标发射鱼雷。"
                    )
                )
                NavalRuleRow(
                    tr("Hit Streak", "İsabet Serisi", "Trefferserie", "Série de touches", "Racha de impactos", "连击奖励"),
                    tr(
                        "Scoring a Hit or Sinking a ship grants an immediate Bonus Shot! Missing passes the turn.",
                        "İsabet ettirmek veya gemi batırmak anında Ekstra Atış hakkı verir! İska sırayı rakibe geçirir.",
                        "Ein Treffer oder Versenken gewährt sofort einen Bonusschuss! Ein Fehlschuss beendet den Zug.",
                        "Toucher ou couler un navire offre immédiatement un tir bonus ! Manquer passe le tour.",
                        "¡Lograr un impacto o hundir un barco otorga un disparo extra inmediato! Fallar cede el turno.",
                        "命中或击沉敌舰可立即获得额外开火机会！未命中则轮换回合。"
                    )
                )
                NavalRuleRow(
                    tr("Victory", "Zafer", "Sieg", "Victoire", "Victoria", "胜利条件"),
                    tr(
                        "Sink every ship in the opposing fleet first.",
                        "Rakip filodaki tüm gemileri ilk batıran kazanır.",
                        "Versenke zuerst alle Schiffe der gegnerischen Flotte.",
                        "Coulez tous les navires de la flotte adverse en premier.",
                        "Hunde todos los barcos de la flota enemiga primero.",
                        "率先击沉敌方舰队的所有舰船即可获胜。"
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = BgDeep),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("Got It", "Anladım", "Verstanden", "Compris", "Entendido", "知道了"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun NavalRuleRow(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = CyanPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(body, color = TextMuted, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
}

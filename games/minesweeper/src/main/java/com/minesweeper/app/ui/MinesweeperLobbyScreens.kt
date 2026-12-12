package com.minesweeper.app.ui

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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.minesweeper.app.bluetooth.DiscoveredBluetoothDevice
import com.minesweeper.app.duel.DuelBoardSize
import com.minesweeper.app.duel.DuelLobbySeat
import com.minesweeper.app.duel.DuelSeatType
import com.minesweeper.app.duel.MinesweeperSessionState

private val BgDeep = Color(0xFF061014)
private val BgMid = Color(0xFF0C2027)
private val GlassCard = Color(0xFF122B34)
private val GlassBorder = Color(0xFF1F4957)
private val TealPrimary = Color(0xFF2DD4BF)
private val CoralSecond = Color(0xFFFB7185)
private val SkyAccent = Color(0xFF38BDF8)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun MinesweeperHomeScreen(
    state: MinesweeperSessionState,
    hasPermissions: Boolean,
    onPlayerNameChange: (String) -> Unit,
    onBoardSizeChange: (DuelBoardSize) -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onStartSolo: () -> Unit,
    onHostBluetoothDuel: () -> Unit,
    onJoinBluetoothDuel: () -> Unit,
    onStartPassAndPlayDuel: () -> Unit,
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
                    colors = listOf(TealPrimary.copy(alpha = 0.14f), Color.Transparent),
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
                MsIconButton(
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
                        Icon(Icons.Rounded.Person, null, tint = TealPrimary, modifier = Modifier.size(15.dp))
                        Text(
                            text = state.playerName.ifBlank { tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家") },
                            color = TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(Icons.Rounded.Edit, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                    }
                }

                MsIconButton(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = tr("Rules", "Kurallar", "Regeln", "Règles", "Reglas", "规则"),
                    onClick = onOpenRules
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            MinesweeperEntryArt(modifier = Modifier.size(120.dp))

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = tr("Minesweeper", "Mayın Tarlası", "Minesweeper", "Démineur", "Buscaminas", "扫雷"),
                color = TextWhite,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = tr(
                    "Logic Sweep & 2P Mine Hunter",
                    "Klasik Tarama & 2K Mayın Avcısı",
                    "Logik-Sweep & 2Sp-Minenjäger",
                    "Logique & Chasseur de Mines 2J",
                    "Barrido Lógico y Cazaminas 2J",
                    "经典排雷与双人夺雷对决"
                ),
                color = TextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Clean Segmented Grid Size Pill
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
                    DuelBoardSize.entries.forEach { sz ->
                        val selected = state.selectedSize == sz
                        Surface(
                            onClick = { onBoardSizeChange(sz) },
                            shape = CircleShape,
                            color = if (selected) TealPrimary else Color.Transparent
                        ) {
                            Text(
                                text = sz.label,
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

            // Primary Hero CTA: Solo Classic
            MsHeroCta(
                title = tr("Play Solo", "Tek Oyna", "Solo spielen", "Jouer en Solo", "Jugar Solo", "单人模式"),
                subtitle = tr(
                    "Classic Minesweeper • Custom sizes",
                    "Klasik Mayın Tarlası • Özel boyutlar",
                    "Klassisches Minesweeper • Eigene Größen",
                    "Démineur classique • Tailles sur mesure",
                    "Buscaminas clásico • Tamaños a medida",
                    "经典扫雷 • 支持自定义尺寸"
                ),
                onClick = onStartSolo
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Bluetooth Mine Hunter Bento
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MsModeTile(
                    title = tr("Host Duel", "Düello Kur", "Duell hosten", "Créer un Duel", "Crear Duelo", "创建对决"),
                    subtitle = tr(
                        "Bluetooth • 2P Flags",
                        "Bluetooth • 2K Bayrak",
                        "Bluetooth • 2Sp Flaggen",
                        "Bluetooth • 2J Drapeaux",
                        "Bluetooth • 2J Banderas",
                        "蓝牙联机 • 双人夺旗"
                    ),
                    icon = Icons.Rounded.Bluetooth,
                    accent = CoralSecond,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onHostBluetoothDuel()
                    }
                )

                MsModeTile(
                    title = tr("Join Duel", "Düelloya Katıl", "Duell beitreten", "Rejoindre", "Unirse a Duelo", "加入对决"),
                    subtitle = tr(
                        "Scan Nearby",
                        "Yakındakileri Tara",
                        "In der Nähe suchen",
                        "Scanner à proximité",
                        "Buscar cercanos",
                        "扫描附近设备"
                    ),
                    icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                    accent = SkyAccent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onJoinBluetoothDuel()
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Clean Pass & Play 2P Duel Card
            Surface(
                onClick = onStartPassAndPlayDuel,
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
                                    "Pass & Play Duel",
                                    "Cihazı El Ele Düello",
                                    "Pass & Play Duell",
                                    "Duel Passe & Joue",
                                    "Duelo Pasa y Juega",
                                    "同机轮流对决"
                                ),
                                color = TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "First to ${state.selectedSize.targetMinesToWin} mines wins",
                                    "İlk ${state.selectedSize.targetMinesToWin} mayını bulan kazanır",
                                    "Wer zuerst ${state.selectedSize.targetMinesToWin} Minen findet, gewinnt",
                                    "Le premier à ${state.selectedSize.targetMinesToWin} mines gagne",
                                    "El primero en ${state.selectedSize.targetMinesToWin} minas gana",
                                    "率先找出 ${state.selectedSize.targetMinesToWin} 颗地雷获胜"
                                ),
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = CoralSecond.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, null, tint = CoralSecond, modifier = Modifier.size(12.dp))
                            Text(
                                text = tr("2P", "2K", "2Sp", "2J", "2J", "2人"),
                                color = CoralSecond,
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
        MsNameDialog(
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
private fun MinesweeperEntryArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = w * 0.06f
        val cell = (w * 0.78f - gap) / 2f
        val sx = w * 0.11f
        val sy = h * 0.11f

        val cells = listOf(
            Offset(sx, sy),
            Offset(sx + cell + gap, sy),
            Offset(sx, sy + cell + gap),
            Offset(sx + cell + gap, sy + cell + gap)
        )

        cells.forEachIndexed { idx, pos ->
            val bg = when (idx) {
                0 -> TealPrimary.copy(alpha = 0.24f)
                3 -> CoralSecond.copy(alpha = 0.24f)
                else -> Color(0xFF173642)
            }
            val stroke = when (idx) {
                0 -> TealPrimary.copy(alpha = 0.65f)
                3 -> CoralSecond.copy(alpha = 0.65f)
                else -> Color.White.copy(alpha = 0.12f)
            }
            drawRoundRect(
                color = bg,
                topLeft = pos,
                size = Size(cell, cell),
                cornerRadius = CornerRadius(22f, 22f)
            )
            drawRoundRect(
                color = stroke,
                topLeft = pos,
                size = Size(cell, cell),
                cornerRadius = CornerRadius(22f, 22f),
                style = Stroke(width = 2.5f)
            )
        }

        // Player 1 Teal Flag in top-left cell
        val p0 = cells[0]
        val pole1 = p0.x + cell * 0.34f
        drawLine(
            color = TextWhite,
            start = Offset(pole1, p0.y + cell * 0.22f),
            end = Offset(pole1, p0.y + cell * 0.78f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        val flag1 = Path().apply {
            moveTo(pole1, p0.y + cell * 0.22f)
            lineTo(p0.x + cell * 0.78f, p0.y + cell * 0.38f)
            lineTo(pole1, p0.y + cell * 0.54f)
            close()
        }
        drawPath(flag1, color = TealPrimary)

        // Player 2 Coral Flag + Naval Mine in bottom-right cell
        val p3 = cells[3]
        val mc = Offset(p3.x + cell * 0.5f, p3.y + cell * 0.5f)
        val r = cell * 0.22f
        for (i in 0 until 4) {
            val angle = i * (Math.PI / 4.0)
            val dx = (kotlin.math.cos(angle) * cell * 0.34f).toFloat()
            val dy = (kotlin.math.sin(angle) * cell * 0.34f).toFloat()
            drawLine(
                color = CoralSecond,
                start = Offset(mc.x - dx, mc.y - dy),
                end = Offset(mc.x + dx, mc.y + dy),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = CoralSecond, radius = r, center = mc)
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = r * 0.28f, center = Offset(mc.x - r * 0.3f, mc.y - r * 0.3f))
    }
}

@Composable
private fun MsIconButton(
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
private fun MsHeroCta(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "msCta"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TealPrimary),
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
private fun MsModeTile(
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
private fun MsNameDialog(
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
                        focusedBorderColor = TealPrimary,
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
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = BgDeep),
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
fun MinesweeperHostLobbyScreen(
    state: MinesweeperSessionState,
    onBoardSizeChange: (DuelBoardSize) -> Unit,
    onMakeDiscoverable: () -> Unit,
    onStartDuel: () -> Unit,
    onCancel: () -> Unit
) {
    val friendJoined = state.lobbySeats.any { it.seatType == DuelSeatType.BLUETOOTH_HUMAN }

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
                    MsIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("Close", "Kapat", "Schließen", "Fermer", "Cerrar", "关闭"),
                        onClick = onCancel
                    )

                    Text(
                        tr("Duel Lobby", "Düello Lobisi", "Duell-Lobby", "Salon de Duel", "Sala de Duelo", "对决大厅"),
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        onClick = onMakeDiscoverable,
                        shape = CircleShape,
                        color = TealPrimary.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Visibility, null, tint = TealPrimary, modifier = Modifier.size(15.dp))
                            Text(
                                tr("Visible", "Görünür", "Sichtbar", "Visible", "Visible", "可见"),
                                color = TealPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Board Size Pill
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Surface(
                        shape = CircleShape,
                        color = GlassCard,
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            DuelBoardSize.entries.forEach { sz ->
                                val selected = state.selectedSize == sz
                                Surface(
                                    onClick = { onBoardSizeChange(sz) },
                                    shape = CircleShape,
                                    color = if (selected) TealPrimary else Color.Transparent
                                ) {
                                    Text(
                                        text = "${sz.label} (${sz.totalMines}m)",
                                        color = if (selected) BgDeep else TextMuted,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                state.lobbySeats.forEach { seat ->
                    DuelSeatCard(seat = seat, isMe = seat.seatIndex == 0)
                }
            }

            Button(
                onClick = onStartDuel,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = BgDeep),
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
                            "Start Bluetooth Duel",
                            "Bluetooth Düellosunu Başlat",
                            "Bluetooth-Duell starten",
                            "Lancer le Duel Bluetooth",
                            "Iniciar Duelo Bluetooth",
                            "开始蓝牙对决"
                        )
                    } else {
                        tr(
                            "Start vs Tactical AI",
                            "Taktik YZ'ye Karşı Başlat",
                            "Gegen Taktik-KI starten",
                            "Lancer contre l'IA Tactique",
                            "Iniciar contra IA Táctica",
                            "开始挑战战术 AI"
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
fun MinesweeperJoinLobbyScreen(
    state: MinesweeperSessionState,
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
                MsIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                    onClick = onCancel
                )

                Text(
                    text = if (state.connectedHostName != null) {
                        val host = state.connectedHostName
                        tr(
                            "$host's Duel",
                            "$host Düellosu",
                            "Duell von $host",
                            "Duel de $host",
                            "Duelo de $host",
                            "$host 的对决"
                        )
                    } else {
                        tr("Nearby Duels", "Yakındaki Düellolar", "Duelle in der Nähe", "Duels à proximité", "Duelos cercanos", "附近的对决")
                    },
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (state.connectedHostName == null) {
                    IconButton(onClick = onRescan) {
                        if (state.isScanningDevices) {
                            CircularProgressIndicator(color = TealPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = tr("Rescan", "Yeniden Tara", "Neu suchen", "Actualiser", "Reescanear", "重新扫描"),
                                tint = TealPrimary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }

            if (state.connectedHostName != null) {
                state.lobbySeats.forEach { seat ->
                    DuelSeatCard(seat = seat, isMe = seat.seatIndex == state.assignedSeat)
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
                        CircularProgressIndicator(color = TealPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Text(
                            tr(
                                "Waiting for host to start…",
                                "Kurucunun başlatması bekleniyor…",
                                "Warte auf Spielstart durch Host…",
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
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = TealPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                            Text(tr("Connecting…", "Bağlanıyor…", "Verbinde…", "Connexion…", "Conectando…", "正在连接…"), color = TextWhite)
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
                                        tr("Scanning nearby devices…", "Yakındaki cihazlar taranıyor…", "Suche Geräte in der Nähe…", "Recherche d'appareils à proximité…", "Buscando dispositivos cercanos…", "正在扫描附近设备…")
                                    } else {
                                        tr("No duels found yet", "Henüz düello bulunamadı", "Noch keine Duelle gefunden", "Aucun duel trouvé", "Aún no se encontraron duelos", "暂未发现对决房间")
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
                                border = BorderStroke(1.dp, if (device.isPaired) TealPrimary.copy(alpha = 0.4f) else GlassBorder),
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
                                                .background(SkyAccent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Bluetooth, null, tint = SkyAccent, modifier = Modifier.size(18.dp))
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
                                    Surface(shape = CircleShape, color = TealPrimary.copy(alpha = 0.16f)) {
                                        Text(
                                            text = tr("Join", "Katıl", "Beitreten", "Rejoindre", "Unirse", "加入"),
                                            color = TealPrimary,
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
private fun DuelSeatCard(seat: DuelLobbySeat, isMe: Boolean) {
    val teamColor = if (seat.seatIndex == 0) TealPrimary else CoralSecond
    val badge = when (seat.seatType) {
        DuelSeatType.HOST_HUMAN -> tr("Host", "Kurucu", "Host", "Hôte", "Anfitrión", "房主")
        DuelSeatType.LOCAL_HUMAN -> tr("Local", "Yerel", "Lokal", "Local", "Local", "本地")
        DuelSeatType.BLUETOOTH_HUMAN -> tr("Connected", "Bağlı", "Verbunden", "Connecté", "Conectado", "已连接")
        DuelSeatType.BOT -> tr("AI Bot", "YZ Bot", "KI-Bot", "Bot IA", "Bot IA", "AI 机器人")
    }
    val icon = when (seat.seatType) {
        DuelSeatType.BOT -> Icons.Rounded.SmartToy
        else -> Icons.Rounded.Flag
    }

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
                        text = seat.name + if (isMe) tr(" (You)", " (Sen)", " (Du)", " (Vous)", " (Tú)", "（你）") else "",
                        color = TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (seat.seatIndex == 0) {
                            tr("Teal Flags", "Turkuaz Bayraklar", "Türkise Flaggen", "Drapeaux Turquoise", "Banderas Turquesa", "青色旗帜")
                        } else {
                            tr("Coral Flags", "Mercan Bayraklar", "Korallen-Flaggen", "Drapeaux Corail", "Banderas Coral", "珊瑚红旗帜")
                        },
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
fun MinesweeperRulesDialog(onDismiss: () -> Unit) {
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
                    tr("How to Play", "Nasıl Oynanır", "Spielregeln", "Comment Jouer", "Cómo Jugar", "游戏规则"),
                    color = TextWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                MsRuleRow(
                    tr("2P Mine Hunter (Flags)", "2K Mayın Avcısı (Bayraklar)", "2Sp-Minenjäger (Flaggen)", "Chasseur de Mines 2J (Drapeaux)", "Cazaminas 2J (Banderas)", "双人夺雷（插旗对战）"),
                    tr(
                        "Share one grid and take turns tapping hidden tiles. Revealing a safe tile passes the turn.",
                        "Aynı tabloyu paylaşın ve sırayla kapalı karelere dokunun. Güvenli kare açmak sırayı rakibe geçirir.",
                        "Teilt ein Feld und deckt abwechselnd Felder auf. Ein sicheres Feld beendet deinen Zug.",
                        "Partagez une grille et touchez les cases à tour de rôle. Une case sûre passe le tour.",
                        "Compartan una cuadrícula y toquen casillas ocultas por turnos. Una casilla segura pasa el turno.",
                        "双方共用同一棋盘轮流翻格，翻开安全格则轮到对方。"
                    )
                )
                MsRuleRow(
                    tr("Capture & Bonus Turn", "Yakala ve Ekstra Hamle", "Erobern & Extrazug", "Capture & Tour Bonus", "Captura y Turno Extra", "夺雷与额外回合"),
                    tr(
                        "Tapping a mine captures it in your flag color (+1 point) and grants an immediate extra turn!",
                        "Mayına dokunmak onu bayrak renginizle ele geçirir (+1 puan) ve anında ekstra hamle hakkı verir!",
                        "Wer eine Mine trifft, markiert sie in seiner Farbe (+1 Punkt) und erhält sofort einen Extrazug!",
                        "Toucher une mine la capture à votre couleur (+1 point) et accorde immédiatement un tour bonus !",
                        "¡Tocar una mina la captura con tu bandera (+1 punto) y otorga un turno extra inmediato!",
                        "翻到地雷即可插上你的颜色旗帜（+1 分），并立即获得额外回合！"
                    )
                )
                MsRuleRow(
                    tr("Winning a Duel", "Düelloyu Kazanma", "Duell gewinnen", "Gagner un Duel", "Ganar un Duelo", "对决获胜条件"),
                    tr(
                        "First player to capture the majority of mines (8/15, 16/31, or 26/51) wins.",
                        "Mayınların çoğunluğunu ilk ele geçiren oyuncu (8/15, 16/31 veya 26/51) kazanır.",
                        "Wer zuerst die Mehrheit der Minen erobert (8/15, 16/31 oder 26/51), gewinnt.",
                        "Le premier joueur à capturer la majorité des mines (8/15, 16/31 ou 26/51) gagne.",
                        "El primer jugador en capturar la mayoría de las minas (8/15, 16/31 o 26/51) gana.",
                        "率先夺得过半数地雷（8/15、16/31 或 26/51）的玩家获胜。"
                    )
                )
                MsRuleRow(
                    tr("Solo Mode", "Tekli Mod", "Solo-Modus", "Mode Solo", "Modo Solo", "单人模式"),
                    tr(
                        "Classic Minesweeper: clear all safe tiles without detonating a mine. Long-press or toggle Flag mode to mark mines.",
                        "Klasik Mayın Tarlası: mayın patlatmadan tüm güvenli kareleri açın. Mayın işaretlemek için basılı tutun veya Bayrak modunu seçin.",
                        "Klassisches Minesweeper: decke alle sicheren Felder auf. Halte gedrückt oder wechsle in den Flaggenmodus zum Markieren.",
                        "Démineur classique : révélez toutes les cases sûres sans exploser. Appui long ou mode Drapeau pour marquer.",
                        "Buscaminas clásico: despeja todas las casillas seguras sin detonar minas. Mantén pulsado o usa el modo Bandera.",
                        "经典扫雷：在不引爆地雷的情况下翻开所有安全格。长按或切换插旗模式可标记地雷。"
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = BgDeep),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr("Got It", "Anladım", "Verstanden", "Compris", "Entendido", "明白了"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MsRuleRow(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = TealPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(body, color = TextMuted, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
}

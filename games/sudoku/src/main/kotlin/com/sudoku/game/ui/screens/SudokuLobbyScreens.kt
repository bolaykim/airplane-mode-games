package com.sudoku.game.ui.screens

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
import androidx.compose.material.icons.rounded.Grid3x3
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.sudoku.game.bluetooth.DiscoveredBluetoothDevice
import com.sudoku.game.model.DuelLobbySeat
import com.sudoku.game.model.DuelSeatType
import com.sudoku.game.model.SudokuDifficulty
import com.sudoku.game.model.uiSudokuBotName
import com.sudoku.game.ui.SudokuSessionState

private val BgDeep = Color(0xFF080614)
private val BgMid = Color(0xFF150F30)
private val GlassCard = Color(0xFF1E1740)
private val GlassBorder = Color(0xFF34296B)
private val VioletPrimary = Color(0xFFA78BFA)
private val SkySecond = Color(0xFF38BDF8)
private val TealAccent = Color(0xFF2DD4BF)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun SudokuHomeScreen(
    state: SudokuSessionState,
    hasPermissions: Boolean,
    onPlayerNameChange: (String) -> Unit,
    onDifficultyChange: (SudokuDifficulty) -> Unit,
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
                    colors = listOf(VioletPrimary.copy(alpha = 0.16f), Color.Transparent),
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
                SudokuIconBtn(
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
                        Icon(Icons.Rounded.Person, null, tint = VioletPrimary, modifier = Modifier.size(15.dp))
                        Text(
                            text = state.playerName.ifBlank {
                                tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
                            },
                            color = TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(Icons.Rounded.Edit, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                    }
                }

                SudokuIconBtn(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = tr("Rules", "Kurallar", "Regeln", "Règles", "Reglas", "规则"),
                    onClick = onOpenRules
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            SudokuEntryArtwork(modifier = Modifier.size(120.dp))

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = tr("Sudoku", "Sudoku", "Sudoku", "Sudoku", "Sudoku", "数独"),
                color = TextWhite,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = tr(
                    "9×9 Logic & 2P Score Duel",
                    "9×9 Mantık ve 2 Kişilik Puan Düellosu",
                    "9×9-Logik & 2-Spieler-Punkteduell",
                    "Logique 9×9 & Duel de score 2J",
                    "Lógica 9×9 y Duelo de puntos 2J",
                    "9×9 逻辑与双人积分对决"
                ),
                color = TextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Clean Segmented Difficulty Pill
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
                    SudokuDifficulty.entries.forEach { diff ->
                        val selected = state.difficulty == diff
                        Surface(
                            onClick = { onDifficultyChange(diff) },
                            shape = CircleShape,
                            color = if (selected) VioletPrimary else Color.Transparent
                        ) {
                            Text(
                                text = diff.uiLabel(),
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

            // Primary Hero CTA: Solo Sudoku
            SudokuHeroCta(
                title = tr("Play Solo", "Tek Başına Oyna", "Solo spielen", "Jouer en solo", "Jugar solo", "单人模式"),
                subtitle = tr(
                    "Classic 9×9 • Notes, Undo & Hints",
                    "Klasik 9×9 • Notlar, Geri Al ve İpucu",
                    "Klassisch 9×9 • Notizen, Rückgängig & Tipps",
                    "Classique 9×9 • Notes, Annuler & Indices",
                    "Clásico 9×9 • Notas, Deshacer y Pistas",
                    "经典 9×9 • 笔记、撤销与提示"
                ),
                onClick = onStartSolo
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Bluetooth Duel Bento
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SudokuModeTile(
                    title = tr("Host Duel", "Düello Kur", "Duell hosten", "Héberger un duel", "Crear duelo", "创建对决"),
                    subtitle = tr("Bluetooth • 2P", "Bluetooth • 2K", "Bluetooth • 2S", "Bluetooth • 2J", "Bluetooth • 2J", "蓝牙 • 双人"),
                    icon = Icons.Rounded.Bluetooth,
                    accent = TealAccent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!hasPermissions) onRequestPermissions()
                        else if (!state.bluetoothEnabled) onEnableBluetooth()
                        else onHostBluetoothDuel()
                    }
                )

                SudokuModeTile(
                    title = tr("Join Duel", "Düelloya Katıl", "Duell beitreten", "Rejoindre un duel", "Unirse a duelo", "加入对决"),
                    subtitle = tr("Scan Nearby", "Yakındakileri Tara", "In der Nähe suchen", "Scanner à proximité", "Buscar cercanos", "扫描附近"),
                    icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                    accent = SkySecond,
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
                                    "Aynı Cihazda Düello",
                                    "Pass & Play-Duell",
                                    "Duel Passe et Joue",
                                    "Duelo Pasa y Juega",
                                    "同机双人对决"
                                ),
                                color = TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Shared 9×9 grid • Line bonuses",
                                    "Ortak 9×9 tablo • Satır bonusları",
                                    "Geteiltes 9×9-Feld • Reihenboni",
                                    "Grille 9×9 partagée • Bonus de ligne",
                                    "Cuadrícula 9×9 compartida • Bonos de línea",
                                    "共享 9×9 棋盘 • 连线奖励"
                                ),
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = SkySecond.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Grid3x3, null, tint = SkySecond, modifier = Modifier.size(12.dp))
                            Text(
                                text = tr("2P", "2K", "2S", "2J", "2J", "双人"),
                                color = SkySecond,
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
        SudokuNameDialog(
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
private fun SudokuEntryArtwork(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.08f
        val gap = w * 0.05f
        val cell = (w - pad * 2 - gap * 2) / 3f

        val tiles = listOf(
            "9" to VioletPrimary,
            "" to Color.Transparent,
            "4" to TextWhite,
            "" to Color.Transparent,
            "5" to SkySecond,
            "" to Color.Transparent,
            "2" to TextWhite,
            "" to Color.Transparent,
            "7" to VioletPrimary
        )

        for (r in 0..2) {
            for (c in 0..2) {
                val idx = r * 3 + c
                val x = pad + c * (cell + gap)
                val y = pad + r * (cell + gap)
                val (digit, color) = tiles[idx]
                val glow = idx == 0 || idx == 4 || idx == 8

                drawRoundRect(
                    color = if (glow) color.copy(alpha = 0.22f) else GlassCard,
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = if (glow) color.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f),
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 2f)
                )
                if (digit.isNotEmpty()) {
                    val measured = measurer.measure(
                        digit,
                        TextStyle(color = color, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    )
                    drawText(
                        measured,
                        topLeft = Offset(
                            x + (cell - measured.size.width) / 2f,
                            y + (cell - measured.size.height) / 2f
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SudokuIconBtn(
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
private fun SudokuHeroCta(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "sudokuCta"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VioletPrimary),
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
private fun SudokuModeTile(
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
private fun SudokuNameDialog(
    currentName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(currentName) }
    val defaultPlayer = tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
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
                        focusedBorderColor = VioletPrimary,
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
                        onClick = { onSave(draft.trim().ifBlank { defaultPlayer }) },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = BgDeep),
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
fun SudokuHostLobbyScreen(
    state: SudokuSessionState,
    onDifficultyChange: (SudokuDifficulty) -> Unit,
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
                    SudokuIconBtn(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("Close", "Kapat", "Schließen", "Fermer", "Cerrar", "关闭"),
                        onClick = onCancel
                    )

                    Text(
                        tr("Duel Lobby", "Düello Lobisi", "Duell-Lobby", "Salon de duel", "Sala de duelo", "对决大厅"),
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

                // Difficulty Pill
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Surface(
                        shape = CircleShape,
                        color = GlassCard,
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            SudokuDifficulty.entries.forEach { diff ->
                                val selected = state.difficulty == diff
                                Surface(
                                    onClick = { onDifficultyChange(diff) },
                                    shape = CircleShape,
                                    color = if (selected) VioletPrimary else Color.Transparent
                                ) {
                                    Text(
                                        text = diff.uiLabel(),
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
                    SudokuLobbySeatCard(seat = seat, isMe = seat.seatIndex == 0)
                }
            }

            Button(
                onClick = onStartDuel,
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = BgDeep),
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
                            "Lancer le duel Bluetooth",
                            "Iniciar duelo Bluetooth",
                            "开始蓝牙对决"
                        )
                    } else {
                        tr(
                            "Start vs Sudoku AI",
                            "Sudoku YZ'ye Karşı Başlat",
                            "Gegen Sudoku-KI starten",
                            "Lancer contre l'IA Sudoku",
                            "Iniciar contra IA Sudoku",
                            "对战数独 AI"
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
fun SudokuJoinLobbyScreen(
    state: SudokuSessionState,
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
                SudokuIconBtn(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                    onClick = onCancel
                )

                val hostName = state.connectedHostName
                Text(
                    text = if (hostName != null) {
                        tr(
                            "$hostName's Duel",
                            "$hostName Düellosu",
                            "Duell von $hostName",
                            "Duel de $hostName",
                            "Duelo de $hostName",
                            "$hostName 的对决"
                        )
                    } else {
                        tr(
                            "Nearby Duels",
                            "Yakındaki Düellolar",
                            "Duelle in der Nähe",
                            "Duels à proximité",
                            "Duelos cercanos",
                            "附近的对决"
                        )
                    },
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (state.connectedHostName == null) {
                    IconButton(onClick = onRescan) {
                        if (state.isScanningDevices) {
                            CircularProgressIndicator(color = VioletPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = tr("Rescan", "Yeniden Tara", "Neu scannen", "Rescanner", "Reescanear", "重新扫描"),
                                tint = VioletPrimary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }

            if (state.connectedHostName != null) {
                state.lobbySeats.forEach { seat ->
                    SudokuLobbySeatCard(seat = seat, isMe = seat.seatIndex == state.assignedSeat)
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
                        CircularProgressIndicator(color = VioletPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Text(
                            tr(
                                "Waiting for host to start…",
                                "Kurucunun başlatması bekleniyor…",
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
                        border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = VioletPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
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
                                            "No duels found yet",
                                            "Henüz düello bulunamadı",
                                            "Noch keine Duelle gefunden",
                                            "Aucun duel trouvé pour l'instant",
                                            "Aún no se encontraron duelos",
                                            "暂未发现对决"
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
                                border = BorderStroke(1.dp, if (device.isPaired) VioletPrimary.copy(alpha = 0.4f) else GlassBorder),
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
                                                    tr("Nearby", "Yakında", "In der Nähe", "À proximité", "Cercano", "附近")
                                                },
                                                color = TextMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Surface(shape = CircleShape, color = VioletPrimary.copy(alpha = 0.16f)) {
                                        Text(
                                            text = tr("Join", "Katıl", "Beitreten", "Rejoindre", "Unirse", "加入"),
                                            color = VioletPrimary,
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
private fun SudokuLobbySeatCard(seat: DuelLobbySeat, isMe: Boolean) {
    val teamColor = if (seat.seatIndex == 0) VioletPrimary else SkySecond
    val badge = when (seat.seatType) {
        DuelSeatType.HOST_HUMAN -> tr("Host", "Kurucu", "Host", "Hôte", "Anfitrión", "房主")
        DuelSeatType.LOCAL_HUMAN -> tr("Local", "Yerel", "Lokal", "Local", "Local", "本地")
        DuelSeatType.BLUETOOTH_HUMAN -> tr("Connected", "Bağlı", "Verbunden", "Connecté", "Conectado", "已连接")
        DuelSeatType.BOT -> tr("AI Bot", "YZ Bot", "KI-Bot", "Bot IA", "Bot IA", "AI 机器人")
    }
    val icon = when (seat.seatType) {
        DuelSeatType.BOT -> Icons.Rounded.SmartToy
        else -> Icons.Rounded.Person
    }
    val seatDisplayName = if (seat.seatType == DuelSeatType.BOT) uiSudokuBotName(seat.name) else seat.name
    val youSuffix = if (isMe) " " + tr("(You)", "(Sen)", "(Du)", "(Vous)", "(Tú)", "(你)") else ""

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
                        text = if (seat.seatIndex == 0) {
                            tr("Violet Ink", "Mor Mürekkep", "Violette Tinte", "Encre violette", "Tinta violeta", "紫罗兰墨水")
                        } else {
                            tr("Cyan Ink", "Camgöbeği Mürekkep", "Cyan-Tinte", "Encre cyan", "Tinta cian", "青色墨水")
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
fun SudokuRulesDialog(onDismiss: () -> Unit) {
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
                        "How to Play Sudoku",
                        "Sudoku Nasıl Oynanır?",
                        "So spielt man Sudoku",
                        "Comment jouer au Sudoku",
                        "Cómo jugar al Sudoku",
                        "数独玩法说明"
                    ),
                    color = TextWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                SudokuRuleRow(
                    tr("9×9 Rule", "9×9 Kuralı", "9×9-Regel", "Règle 9×9", "Regla 9×9", "9×9 规则"),
                    tr(
                        "Fill every row, column, and 3×3 box with digits 1–9 without repeats.",
                        "Her satırı, sütunu ve 3×3 kutuyu tekrar etmeden 1–9 rakamlarıyla doldurun.",
                        "Fülle jede Zeile, Spalte und 3×3-Box ohne Wiederholung mit den Ziffern 1–9.",
                        "Remplissez chaque ligne, colonne et bloc 3×3 avec les chiffres 1 à 9 sans répétition.",
                        "Completa cada fila, columna y bloque 3×3 con dígitos del 1 al 9 sin repetir.",
                        "在每一行、每一列和每个 3×3 宫格内填入 1–9，且不能重复。"
                    )
                )
                SudokuRuleRow(
                    tr("2P Sudoku Duel", "2 Kişilik Sudoku Düellosu", "2-Spieler-Sudoku-Duell", "Duel Sudoku 2J", "Duelo Sudoku 2J", "双人数独对决"),
                    tr(
                        "Share one puzzle and take turns placing digits. Correct digits score +10 pts.",
                        "Tek bulmacayı paylaşın ve sırayla rakam yerleştirin. Doğru rakamlar +10 puan kazandırır.",
                        "Teilt euch ein Rätsel und setzt abwechselnd Ziffern. Richtige Ziffern bringen +10 Pkt.",
                        "Partagez une grille et placez des chiffres à tour de rôle. Chaque bon chiffre rapporte +10 pts.",
                        "Compartan un tablero y coloquen dígitos por turnos. Los aciertos suman +10 pts.",
                        "共用同一棋盘轮流填数，填对数字得 +10 分。"
                    )
                )
                SudokuRuleRow(
                    tr("Line & Box Bonus", "Satır ve Kutu Bonusu", "Reihen- & Box-Bonus", "Bonus Ligne & Bloc", "Bono de Línea y Bloque", "行列与宫格奖励"),
                    tr(
                        "Completing any Row, Column, or 3×3 Box awards +15 bonus pts AND grants an Extra Turn!",
                        "Herhangi bir satır, sütun veya 3×3 kutuyu tamamlamak +15 bonus puan VE ekstra hamle hakkı verir!",
                        "Das Vollenden einer Zeile, Spalte oder 3×3-Box bringt +15 Bonuspunkte UND einen Extrazug!",
                        "Compléter une ligne, une colonne ou un bloc 3×3 offre +15 pts bonus ET un tour supplémentaire !",
                        "¡Completar cualquier fila, columna o bloque 3×3 otorga +15 pts extra Y un turno adicional!",
                        "完成任意一行、一列或 3×3 宫格可额外获得 +15 分并奖励一次额外回合！"
                    )
                )
                SudokuRuleRow(
                    tr("Wrong Guess", "Yanlış Tahmin", "Falscher Tipp", "Mauvaise réponse", "Intento fallido", "填错惩罚"),
                    tr(
                        "Entering an incorrect digit deducts 5 pts and passes the turn.",
                        "Yanlış rakam girmek 5 puan düşürür ve sırayı rakibe geçirir.",
                        "Eine falsche Ziffer zieht 5 Pkt. ab und beendet den Zug.",
                        "Un chiffre incorrect retire 5 pts et passe le tour.",
                        "Ingresar un dígito incorrecto resta 5 pts y cede el turno.",
                        "填入错误数字扣 5 分并轮换回合。"
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = BgDeep),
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
private fun SudokuRuleRow(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = VioletPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(body, color = TextMuted, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
}

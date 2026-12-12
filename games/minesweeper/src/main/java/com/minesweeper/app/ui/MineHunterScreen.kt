package com.minesweeper.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.minesweeper.app.duel.DuelGameView
import com.minesweeper.app.duel.DuelSessionRole
import com.minesweeper.app.duel.PublicDuelCell
import com.minesweeper.app.duel.PublicDuelPlayer
import kotlin.math.roundToInt

private val BgDeep = Color(0xFF061014)
private val BgMid = Color(0xFF0C1E26)
private val GlassSurface = Color(0xFF122B34)
private val GlassBorder = Color(0xFF1F4957)
private val TealSeat0 = Color(0xFF2DD4BF)
private val CoralSeat1 = Color(0xFFFB7185)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

private val NumberPalette = listOf(
    Color(0xFF60A5FA), // 1
    Color(0xFF4ADE80), // 2
    Color(0xFFF87171), // 3
    Color(0xFFA78BFA), // 4
    Color(0xFFFB923C), // 5
    Color(0xFF2DD4BF), // 6
    Color(0xFFE2E8F0), // 7
    Color(0xFF94A3B8)  // 8
)

@Composable
fun MineHunterScreen(
    view: DuelGameView,
    role: DuelSessionRole,
    onCellTap: (Int, Int) -> Unit,
    onRematch: () -> Unit,
    onOpenRules: () -> Unit,
    onLeaveDuel: () -> Unit
) {
    var zoomScale by rememberSaveable { mutableFloatStateOf(1f) }
    val haptics = LocalHapticFeedback.current

    val canActNow = view.winnerSeat == null &&
        (view.isPassAndPlay || view.currentTurnSeat == view.mySeatIndex)

    val p0 = view.players.getOrNull(0)
    val p1 = view.players.getOrNull(1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgMid, BgDeep)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Minimal Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onLeaveDuel,
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            tr("Leave", "Ayrıl", "Verlassen", "Quitter", "Salir", "离开"),
                            tint = TextWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr(
                                "First to ${view.targetScore}",
                                "Hedef: ${view.targetScore}",
                                "Zuerst auf ${view.targetScore}",
                                "Premier à ${view.targetScore}",
                                "Primero a ${view.targetScore}",
                                "先到 ${view.targetScore} 胜"
                            ),
                            color = TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(TextMuted)
                        )
                        Text(
                            text = tr(
                                "${view.remainingUnfoundMines} left",
                                "${view.remainingUnfoundMines} kaldı",
                                "${view.remainingUnfoundMines} übrig",
                                "${view.remainingUnfoundMines} restantes",
                                "${view.remainingUnfoundMines} restantes",
                                "剩 ${view.remainingUnfoundMines} 颗"
                            ),
                            color = TextMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    onClick = onOpenRules,
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.HelpOutline,
                            tr("Rules", "Kurallar", "Regeln", "Règles", "Reglas", "规则"),
                            tint = TextWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 2. Dual Player Scoreboard
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (p0 != null) {
                    DuelScoreCard(
                        player = p0,
                        accent = TealSeat0,
                        targetScore = view.targetScore,
                        bonusTurn = p0.isCurrentTurn && view.bonusTurnActive,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (p1 != null) {
                    DuelScoreCard(
                        player = p1,
                        accent = CoralSeat1,
                        targetScore = view.targetScore,
                        bonusTurn = p1.isCurrentTurn && view.bonusTurnActive,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Shared Mine Hunter Grid
            MineHunterGrid(
                view = view,
                zoomScale = zoomScale,
                canActNow = canActNow,
                onCellTap = { r, c ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCellTap(r, c)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            // 4. Bottom Turn Pill + Zoom Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeColor = if (view.currentTurnSeat == 0) TealSeat0 else CoralSeat1
                val activeName = view.players.getOrNull(view.currentTurnSeat)?.name
                    ?: tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
                Surface(
                    shape = CircleShape,
                    color = activeColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, activeColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Flag, null, tint = activeColor, modifier = Modifier.size(14.dp))
                        Text(
                            text = when {
                                view.isPassAndPlay -> tr(
                                    "$activeName's Turn",
                                    "Sıra: $activeName",
                                    "$activeName ist am Zug",
                                    "Tour de $activeName",
                                    "Turno de $activeName",
                                    "轮到 $activeName"
                                )
                                canActNow -> tr(
                                    "Your Turn • Hunt a Mine",
                                    "Sıra Sende • Mayın Avla",
                                    "Dein Zug • Suche eine Mine",
                                    "Votre Tour • Chassez une Mine",
                                    "Tu Turno • Caza una Mina",
                                    "轮到你 • 寻找地雷"
                                )
                                else -> tr(
                                    "$activeName's Turn…",
                                    "$activeName oynuyor…",
                                    "$activeName ist am Zug…",
                                    "Tour de $activeName…",
                                    "Turno de $activeName…",
                                    "轮到 $activeName…"
                                )
                            },
                            color = activeColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Compact Zoom Pill
                Surface(
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(34.dp)
                    ) {
                        IconButton(
                            onClick = { zoomScale = (zoomScale - 0.2f).coerceAtLeast(0.7f) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Remove,
                                tr("Zoom out", "Uzaklaştır", "Verkleinern", "Dézoomer", "Alejar", "缩小"),
                                tint = TextWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "${(zoomScale * 100).roundToInt()}%",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { zoomScale = 1f }
                                .padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.2f).coerceAtMost(1.8f) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                tr("Zoom in", "Yakınlaştır", "Vergrößern", "Zoomer", "Acercar", "放大"),
                                tint = TextWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (view.winnerSeat != null) {
            DuelVictoryDialog(
                view = view,
                canRematch = role != DuelSessionRole.BLUETOOTH_CLIENT,
                onRematch = onRematch,
                onLeaveDuel = onLeaveDuel
            )
        }
    }
}

@Composable
private fun DuelScoreCard(
    player: PublicDuelPlayer,
    accent: Color,
    targetScore: Int,
    bonusTurn: Boolean,
    modifier: Modifier = Modifier
) {
    val active = player.isCurrentTurn
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) accent.copy(alpha = 0.14f) else GlassSurface,
        border = BorderStroke(
            width = if (active) 2.dp else 1.dp,
            color = if (active) accent else GlassBorder
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Flag, null, tint = accent, modifier = Modifier.size(14.dp))
                    Text(
                        text = player.name,
                        color = TextWhite,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (bonusTurn) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, null, tint = accent, modifier = Modifier.size(12.dp))
                        Text(
                            text = tr("EXTRA TURN", "EKSTRA HAMLE", "EXTRAZUG", "TOUR BONUS", "TURNO EXTRA", "额外回合"),
                            color = accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Text(
                        text = tr("Goal: $targetScore", "Hedef: $targetScore", "Ziel: $targetScore", "Objectif : $targetScore", "Meta: $targetScore", "目标：$targetScore"),
                        color = TextMuted,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Text(
                text = "${player.score}",
                color = accent,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun MineHunterGrid(
    view: DuelGameView,
    zoomScale: Float,
    canActNow: Boolean,
    onCellTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val spacing = 3.dp
        val fitTileWidth = (maxWidth - spacing * (view.cols + 1)) / view.cols
        val baseTileSize = fitTileWidth.coerceIn(28.dp, 42.dp)
        val tileSize = (baseTileSize * zoomScale).coerceIn(22.dp, 64.dp)

        val hScroll = rememberScrollState()
        val vScroll = rememberScrollState()

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0A181E),
            border = BorderStroke(1.5.dp, GlassBorder),
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .horizontalScroll(hScroll)
                    .verticalScroll(vScroll)
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                    view.board.forEach { rowCells ->
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                            rowCells.forEach { cell ->
                                val isLastMove = view.lastMoveRow == cell.row && view.lastMoveCol == cell.col
                                DuelCellTile(
                                    cell = cell,
                                    size = tileSize,
                                    isLastMove = isLastMove,
                                    enabled = canActNow && !cell.isRevealed,
                                    onTap = { onCellTap(cell.row, cell.col) }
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
private fun DuelCellTile(
    cell: PublicDuelCell,
    size: Dp,
    isLastMove: Boolean,
    enabled: Boolean,
    onTap: () -> Unit
) {
    val cornerRadius = (size.value * 0.24f).coerceIn(5f, 10f).dp
    val isEven = (cell.row + cell.col) % 2 == 0
    val scale by animateFloatAsState(
        targetValue = if (cell.isRevealed) 1f else 0.98f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "duelTileScale"
    )

    val capturedSeat = cell.capturedBySeat
    val captureAccent = when (capturedSeat) {
        0 -> TealSeat0
        1 -> CoralSeat1
        else -> null
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .then(
                when {
                    captureAccent != null -> Modifier
                        .background(captureAccent.copy(alpha = 0.24f))
                        .border(
                            width = if (isLastMove) 2.dp else 1.2.dp,
                            color = captureAccent,
                            shape = RoundedCornerShape(cornerRadius)
                        )
                    cell.isRevealed -> Modifier
                        .background(if (isEven) Color(0xFF10232B) else Color(0xFF0D1D24))
                        .border(
                            width = if (isLastMove) 1.5.dp else 0.75.dp,
                            color = if (isLastMove) Color.White.copy(alpha = 0.45f) else Color(0xFF193642),
                            shape = RoundedCornerShape(cornerRadius)
                        )
                    else -> Modifier.background(
                        Brush.verticalGradient(listOf(Color(0xFF284654), Color(0xFF1B323D)))
                    )
                }
            )
            .clickable(enabled = enabled, onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        if (!cell.isRevealed) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rPx = cornerRadius.toPx()
                val stroke = (this.size.minDimension * 0.06f).coerceIn(1.2f, 2.2f)
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(0.5f, 0.5f),
                    size = Size(this.size.width - 1f, this.size.height - 1f),
                    cornerRadius = CornerRadius(rPx, rPx),
                    style = Stroke(width = stroke)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(rPx * 0.8f, stroke * 0.8f),
                    end = Offset(this.size.width - rPx * 0.8f, stroke * 0.8f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        } else if (captureAccent != null) {
            CapturedFlagGraphic(
                accent = captureAccent,
                modifier = Modifier.size(size * 0.64f)
            )
        } else if (cell.isUnclaimedEndMine) {
            UnclaimedMineDot(modifier = Modifier.size(size * 0.50f))
        } else if (cell.adjacentMines > 0) {
            val cIdx = (cell.adjacentMines - 1).coerceIn(0, NumberPalette.lastIndex)
            Text(
                text = "${cell.adjacentMines}",
                color = NumberPalette[cIdx],
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.48f).sp
            )
        }
    }
}

@Composable
private fun CapturedFlagGraphic(
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val poleX = w * 0.28f
        val topY = h * 0.14f
        val botY = h * 0.84f
        val stroke = (minOf(w, h) * 0.10f).coerceAtLeast(1.8f)

        drawLine(
            color = Color.White,
            start = Offset(w * 0.16f, botY),
            end = Offset(w * 0.62f, botY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(poleX, topY),
            end = Offset(poleX, botY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val pennant = Path().apply {
            moveTo(poleX, topY)
            lineTo(w * 0.88f, h * 0.34f)
            lineTo(poleX, h * 0.56f)
            close()
        }
        drawPath(pennant, color = accent)
    }
}

@Composable
private fun UnclaimedMineDot(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.32f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = TextMuted.copy(alpha = 0.45f), radius = r, center = center)
    }
}

@Composable
private fun DuelVictoryDialog(
    view: DuelGameView,
    canRematch: Boolean,
    onRematch: () -> Unit,
    onLeaveDuel: () -> Unit
) {
    val winnerIdx = view.winnerSeat ?: 0
    val winner = view.players.getOrNull(winnerIdx)
    val accent = if (winnerIdx == 0) TealSeat0 else CoralSeat1

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = GlassSurface,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = accent, modifier = Modifier.size(26.dp))
                }

                val winnerName = winner?.name ?: tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
                Text(
                    text = tr(
                        "$winnerName Wins!",
                        "$winnerName Kazandı!",
                        "$winnerName gewinnt!",
                        "$winnerName gagne !",
                        "¡$winnerName gana!",
                        "$winnerName 获胜！"
                    ),
                    color = accent,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    view.players.forEach { p ->
                        val pColor = if (p.seatIndex == 0) TealSeat0 else CoralSeat1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Flag, null, tint = pColor, modifier = Modifier.size(16.dp))
                                Text(p.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Text(
                                text = tr(
                                    "${p.score} mines",
                                    "${p.score} mayın",
                                    "${p.score} Minen",
                                    "${p.score} mines",
                                    "${p.score} minas",
                                    "${p.score} 颗地雷"
                                ),
                                color = pColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                if (canRematch) {
                    Button(
                        onClick = onRematch,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = BgDeep),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            tr("Play Again", "Tekrar Oyna", "Nochmal spielen", "Rejouer", "Jugar de nuevo", "再来一局"),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Text(
                        tr("Waiting for host…", "Kurucu bekleniyor…", "Warte auf Host…", "En attente de l'hôte…", "Esperando al anfitrión…", "等待房主…"),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = onLeaveDuel,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("Leave Duel", "Düellodan Ayrıl", "Duell verlassen", "Quitter le duel", "Salir del duelo", "离开对决"),
                        color = TextMuted
                    )
                }
            }
        }
    }
}

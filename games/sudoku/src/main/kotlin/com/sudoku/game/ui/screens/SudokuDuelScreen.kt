package com.sudoku.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.sudoku.game.model.PublicDuelCell
import com.sudoku.game.model.PublicDuelPlayer
import com.sudoku.game.model.SudokuDuelView
import com.sudoku.game.model.uiSudokuBotName
import com.sudoku.game.ui.DuelSessionRole

private val BgDeep = Color(0xFF080614)
private val BgMid = Color(0xFF140F2D)
private val GlassSurface = Color(0xFF1E1740)
private val GlassBorder = Color(0xFF34296B)
private val VioletSeat0 = Color(0xFFA78BFA)
private val SkySeat1 = Color(0xFF38BDF8)
private val ErrorRose = Color(0xFFF43F5E)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun SudokuDuelScreen(
    view: SudokuDuelView,
    role: DuelSessionRole,
    selectedRow: Int?,
    selectedCol: Int?,
    onSelectCell: (Int, Int) -> Unit,
    onDigitTap: (Int) -> Unit,
    onRematch: () -> Unit,
    onOpenRules: () -> Unit,
    onLeaveDuel: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val canActNow = view.winnerSeat == null &&
        (view.isPassAndPlay || view.currentTurnSeat == view.mySeatIndex)

    val selectedCell = if (selectedRow != null && selectedCol != null) {
        view.board[selectedRow][selectedCol]
    } else null
    val selectedValue = selectedCell?.value?.takeIf { it != 0 }
    val canPlaceDigitNow = canActNow && selectedCell != null && selectedCell.value == 0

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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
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
                    modifier = Modifier.size(38.dp)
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
                            text = view.difficulty.uiLabel(),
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
                                "${view.emptyCellsRemaining} left",
                                "${view.emptyCellsRemaining} kaldı",
                                "${view.emptyCellsRemaining} übrig",
                                "${view.emptyCellsRemaining} restantes",
                                "${view.emptyCellsRemaining} restantes",
                                "剩余 ${view.emptyCellsRemaining} 格"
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
                    modifier = Modifier.size(38.dp)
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

            // 2. Dual Scoreboard Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (p0 != null) {
                    SudokuDuelScoreCard(
                        player = p0,
                        accent = VioletSeat0,
                        bonusTurn = p0.isCurrentTurn && view.bonusTurnActive,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (p1 != null) {
                    SudokuDuelScoreCard(
                        player = p1,
                        accent = SkySeat1,
                        bonusTurn = p1.isCurrentTurn && view.bonusTurnActive,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Shared 9x9 Duel Grid
            DuelBoardGrid(
                view = view,
                selectedRow = selectedRow,
                selectedCol = selectedCol,
                selectedValue = selectedValue,
                activeAccent = if (view.currentTurnSeat == 0) VioletSeat0 else SkySeat1,
                onSelectCell = onSelectCell,
                modifier = Modifier.fillMaxWidth()
            )

            // 4. Turn Prompt Pill + 1..9 Number Pad
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val activeColor = if (view.currentTurnSeat == 0) VioletSeat0 else SkySeat1
                val activePlayer = view.players.getOrNull(view.currentTurnSeat)
                val activeName = if (activePlayer != null) {
                    if (activePlayer.isBot) uiSudokuBotName(activePlayer.name) else activePlayer.name
                } else {
                    tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
                }

                Surface(
                    shape = CircleShape,
                    color = if (view.lastMoveWasWrong) ErrorRose.copy(alpha = 0.16f) else activeColor.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (view.lastMoveWasWrong) ErrorRose.copy(alpha = 0.55f) else activeColor.copy(alpha = 0.45f)
                    )
                ) {
                    val promptText = when {
                        view.lastMoveWasWrong && canActNow -> tr(
                            "Wrong (${view.lastWrongDigit})! Your turn now",
                            "Yanlış (${view.lastWrongDigit})! Sıra sende",
                            "Falsch (${view.lastWrongDigit})! Du bist dran",
                            "Faux (${view.lastWrongDigit}) ! À votre tour",
                            "¡Incorrecto (${view.lastWrongDigit})! Tu turno",
                            "填错 (${view.lastWrongDigit})！轮到你了"
                        )
                        canPlaceDigitNow -> {
                            val rNum = selectedRow!! + 1
                            val cNum = selectedCol!! + 1
                            tr(
                                "Pick digit for ($rNum, $cNum)",
                                "($rNum, $cNum) için rakam seç",
                                "Ziffer für ($rNum, $cNum) wählen",
                                "Choisissez un chiffre pour ($rNum, $cNum)",
                                "Elige dígito para ($rNum, $cNum)",
                                "为 ($rNum, $cNum) 选择数字"
                            )
                        }
                        canActNow -> tr(
                            "$activeName's turn • Select an empty cell",
                            "Sıra: $activeName • Boş bir hücre seç",
                            "$activeName ist dran • Leeres Feld wählen",
                            "Tour de $activeName • Choisissez une case vide",
                            "Turno de $activeName • Elige una celda vacía",
                            "$activeName 的回合 • 请选择空格"
                        )
                        else -> tr(
                            "$activeName is thinking…",
                            "$activeName düşünüyor…",
                            "$activeName überlegt…",
                            "$activeName réfléchit…",
                            "$activeName está pensando…",
                            "$activeName 思考中…"
                        )
                    }
                    Text(
                        text = promptText,
                        color = if (view.lastMoveWasWrong) ErrorRose else activeColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (digit in 1..9) {
                        val rem = view.remainingCountForDigit(digit)
                        val enabled = canPlaceDigitNow && rem > 0
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDigitTap(digit)
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(14.dp),
                            color = if (selectedValue == digit) activeColor else GlassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (enabled) activeColor.copy(alpha = 0.45f) else GlassBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .alpha(if (rem == 0) 0.28f else if (!canPlaceDigitNow) 0.65f else 1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$digit",
                                    color = if (selectedValue == digit) BgDeep else TextWhite,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 20.sp
                                )
                                Text(
                                    text = "$rem",
                                    color = if (selectedValue == digit) BgDeep.copy(alpha = 0.7f) else TextMuted,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        if (view.winnerSeat != null) {
            SudokuDuelWinDialog(
                view = view,
                canRematch = role != DuelSessionRole.BLUETOOTH_CLIENT,
                onRematch = onRematch,
                onLeaveDuel = onLeaveDuel
            )
        }
    }
}

@Composable
private fun SudokuDuelScoreCard(
    player: PublicDuelPlayer,
    accent: Color,
    bonusTurn: Boolean,
    modifier: Modifier = Modifier
) {
    val active = player.isCurrentTurn
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) accent.copy(alpha = 0.15f) else GlassSurface,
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
                Text(
                    text = if (player.isBot) uiSudokuBotName(player.name) else player.name,
                    color = TextWhite,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (bonusTurn) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, null, tint = accent, modifier = Modifier.size(12.dp))
                        Text(
                            text = tr("BONUS TURN", "BONUS HAMLE", "BONUSZUG", "TOUR BONUS", "TURNO EXTRA", "奖励回合"),
                            color = accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Text(
                        text = if (active) {
                            tr("Playing", "Oynuyor", "Am Zug", "Joue", "Jugando", "行动中")
                        } else {
                            tr("Waiting", "Bekliyor", "Wartet", "En attente", "Esperando", "等待中")
                        },
                        color = if (active) accent else TextMuted,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Text(
                text = "${player.score}",
                color = accent,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun DuelBoardGrid(
    view: SudokuDuelView,
    selectedRow: Int?,
    selectedCol: Int?,
    selectedValue: Int?,
    activeAccent: Color,
    onSelectCell: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF100B24),
        border = BorderStroke(2.dp, activeAccent.copy(alpha = 0.5f)),
        shadowElevation = 10.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0..8) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        for (c in 0..8) {
                            val cell = view.board[r][c]
                            val isSelected = selectedRow == r && selectedCol == c
                            val isPeer = !isSelected && selectedRow != null && selectedCol != null &&
                                (selectedRow == r || selectedCol == c ||
                                    ((selectedRow / 3 == r / 3) && (selectedCol / 3 == c / 3)))
                            val isSameNumber = !isSelected && selectedValue != null && cell.value == selectedValue
                            val isLastMove = view.lastMoveRow == r && view.lastMoveCol == c

                            DuelCellBox(
                                cell = cell,
                                isSelected = isSelected,
                                isPeer = isPeer,
                                isSameNumber = isSameNumber,
                                isLastMove = isLastMove,
                                wasLastWrong = isLastMove && view.lastMoveWasWrong,
                                activeAccent = activeAccent,
                                onTap = { onSelectCell(r, c) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                        }
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val stepX = size.width / 9f
                val stepY = size.height / 9f

                for (i in 1..8) {
                    val isBoxLine = i % 3 == 0
                    val strokeW = if (isBoxLine) 2.2.dp.toPx() else 0.7.dp.toPx()
                    val lineColor = if (isBoxLine) VioletSeat0.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.09f)

                    drawLine(
                        color = lineColor,
                        start = Offset(stepX * i, 0f),
                        end = Offset(stepX * i, size.height),
                        strokeWidth = strokeW
                    )
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, stepY * i),
                        end = Offset(size.width, stepY * i),
                        strokeWidth = strokeW
                    )
                }
            }
        }
    }
}

@Composable
private fun DuelCellBox(
    cell: PublicDuelCell,
    isSelected: Boolean,
    isPeer: Boolean,
    isSameNumber: Boolean,
    isLastMove: Boolean,
    wasLastWrong: Boolean,
    activeAccent: Color,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        wasLastWrong -> ErrorRose.copy(alpha = 0.28f)
        isSelected -> activeAccent.copy(alpha = 0.34f)
        isLastMove -> Color.White.copy(alpha = 0.14f)
        isSameNumber -> activeAccent.copy(alpha = 0.20f)
        isPeer -> activeAccent.copy(alpha = 0.08f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .background(bg)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        if (cell.value != 0) {
            val digitColor = when {
                cell.isGiven -> TextWhite
                cell.placedBySeat == 0 -> VioletSeat0
                cell.placedBySeat == 1 -> SkySeat1
                else -> TextWhite
            }
            Text(
                text = "${cell.value}",
                color = digitColor,
                fontSize = 20.sp,
                fontWeight = if (cell.isGiven) FontWeight.Bold else FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun SudokuDuelWinDialog(
    view: SudokuDuelView,
    canRematch: Boolean,
    onRematch: () -> Unit,
    onLeaveDuel: () -> Unit
) {
    val isTie = view.winnerSeat == -1
    val winnerIdx = (view.winnerSeat ?: 0).coerceAtLeast(0)
    val winner = view.players.getOrNull(winnerIdx)
    val accent = if (winnerIdx == 0) VioletSeat0 else SkySeat1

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

                val winnerName = if (winner != null) {
                    if (winner.isBot) uiSudokuBotName(winner.name) else winner.name
                } else {
                    tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
                }

                Text(
                    text = if (isTie) {
                        tr("It's a Tie!", "Berabere!", "Unentschieden!", "Égalité !", "¡Empate!", "平局！")
                    } else {
                        tr(
                            "$winnerName Wins!",
                            "$winnerName Kazandı!",
                            "$winnerName gewinnt!",
                            "$winnerName gagne !",
                            "¡$winnerName gana!",
                            "$winnerName 获胜！"
                        )
                    },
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
                        val pColor = if (p.seatIndex == 0) VioletSeat0 else SkySeat1
                        val pName = if (p.isBot) uiSudokuBotName(p.name) else p.name
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(pName, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = tr(
                                    "${p.score} pts",
                                    "${p.score} puan",
                                    "${p.score} Pkt.",
                                    "${p.score} pts",
                                    "${p.score} pts",
                                    "${p.score} 分"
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
                        tr(
                            "Waiting for host…",
                            "Kurucu bekleniyor…",
                            "Warten auf Host…",
                            "En attente de l'hôte…",
                            "Esperando al anfitrión…",
                            "等待房主…"
                        ),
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

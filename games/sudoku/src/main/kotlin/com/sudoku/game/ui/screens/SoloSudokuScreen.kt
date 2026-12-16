package com.sudoku.game.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.ads.AdManager
import com.airplanemodegames.i18n.tr
import com.sudoku.game.model.SoloSudokuCell
import com.sudoku.game.model.SoloSudokuState
import com.sudoku.game.model.SudokuDifficulty

private val BgDeep = Color(0xFF080614)
private val BgMid = Color(0xFF140F2D)
private val GlassSurface = Color(0xFF1E1740)
private val GlassBorder = Color(0xFF34296B)
private val VioletPrimary = Color(0xFFA78BFA)
private val SkyAccent = Color(0xFF38BDF8)
private val ErrorRose = Color(0xFFF43F5E)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun SoloSudokuScreen(
    state: SoloSudokuState,
    onCellTap: (Int, Int) -> Unit,
    onDigitTap: (Int) -> Unit,
    onToggleNotes: () -> Unit,
    onErase: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onAddRewardedHints: () -> Unit = {},
    onSelectDifficulty: (SudokuDifficulty) -> Unit,
    onOpenRules: () -> Unit,
    onBack: () -> Unit
) {
    val selectedValue = if (state.selectedRow != null && state.selectedCol != null) {
        state.board[state.selectedRow][state.selectedCol].value.takeIf { it != 0 }
    } else null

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
                    onClick = onBack,
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                            tint = TextWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Difficulty Switcher Pill
                Surface(
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        SudokuDifficulty.entries.forEach { diff ->
                            val selected = state.difficulty == diff
                            Surface(
                                onClick = { if (!selected) onSelectDifficulty(diff) },
                                shape = CircleShape,
                                color = if (selected) VioletPrimary else Color.Transparent
                            ) {
                                Text(
                                    text = diff.uiLabel(),
                                    color = if (selected) BgDeep else TextMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { onSelectDifficulty(state.difficulty) },
                        shape = CircleShape,
                        color = GlassSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Refresh,
                                tr("New Game", "Yeni Oyun", "Neues Spiel", "Nouvelle partie", "Nueva partida", "新游戏"),
                                tint = TextWhite,
                                modifier = Modifier.size(18.dp)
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
            }

            // 2. Compact Stats Strip (Mistakes • Timer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = GlassSurface.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = tr(
                            "Mistakes: ${state.mistakes}",
                            "Hata: ${state.mistakes}",
                            "Fehler: ${state.mistakes}",
                            "Erreurs : ${state.mistakes}",
                            "Errores: ${state.mistakes}",
                            "失误：${state.mistakes}"
                        ),
                        color = if (state.mistakes > 0) ErrorRose else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = GlassSurface.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = formatClock(state.elapsedSeconds),
                        color = TextWhite,
                        fontSize = 12.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // 3. Crisp 9x9 Sudoku Grid
            SoloBoardGrid(
                state = state,
                selectedValue = selectedValue,
                onCellTap = onCellTap,
                modifier = Modifier.fillMaxWidth()
            )

            // 4. Sleek Tool Row + 1..9 Number Pad
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SoloToolButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        label = tr("Undo", "Geri Al", "Rückgängig", "Annuler", "Deshacer", "撤销"),
                        enabled = state.canUndo,
                        active = false,
                        onClick = onUndo
                    )
                    SoloToolButton(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        label = tr("Erase", "Sil", "Löschen", "Effacer", "Borrar", "擦除"),
                        enabled = true,
                        active = false,
                        onClick = onErase
                    )
                    SoloToolButton(
                        icon = Icons.Rounded.EditNote,
                        label = if (state.notesMode) {
                            tr("Notes ON", "Not AÇIK", "Notizen AN", "Notes ON", "Notas SÍ", "笔记开")
                        } else {
                            tr("Notes", "Notlar", "Notizen", "Notes", "Notas", "笔记")
                        },
                        enabled = true,
                        active = state.notesMode,
                        onClick = onToggleNotes
                    )
                    val context = LocalContext.current
                    val rewardedReady by AdManager.isRewardedReady.collectAsState()
                    val canWatchForHints = state.hintsRemaining == 0 && rewardedReady
                    SoloToolButton(
                        icon = Icons.Rounded.Lightbulb,
                        label = if (canWatchForHints) {
                            tr("+3 (Ad)", "+3 (Reklam)", "+3 (Ad)", "+3 (Pub)", "+3 (Ad)", "+3 (广告)")
                        } else {
                            tr(
                                "Hint (${state.hintsRemaining})",
                                "İpucu (${state.hintsRemaining})",
                                "Tipp (${state.hintsRemaining})",
                                "Indice (${state.hintsRemaining})",
                                "Pista (${state.hintsRemaining})",
                                "提示 (${state.hintsRemaining})"
                            )
                        },
                        enabled = state.hintsRemaining > 0 || canWatchForHints,
                        active = canWatchForHints,
                        onClick = {
                            if (state.hintsRemaining > 0) {
                                onHint()
                            } else if (canWatchForHints) {
                                val act = context as? Activity
                                if (act != null) {
                                    AdManager.showRewardedAd(
                                        activity = act,
                                        onRewardEarned = { _, _ -> onAddRewardedHints() }
                                    )
                                }
                            }
                        }
                    )
                }

                // 1..9 Tactile Number Keys
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (digit in 1..9) {
                        val rem = state.remainingCountForDigit(digit)
                        val isExhausted = rem == 0 && !state.notesMode
                        val isHighlightedDigit = selectedValue == digit
                        Surface(
                            onClick = { onDigitTap(digit) },
                            enabled = !isExhausted,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isHighlightedDigit) VioletPrimary else GlassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isHighlightedDigit) VioletPrimary else GlassBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .alpha(if (isExhausted) 0.30f else 1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$digit",
                                    color = if (isHighlightedDigit) BgDeep else TextWhite,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 20.sp
                                )
                                Text(
                                    text = "$rem",
                                    color = if (isHighlightedDigit) BgDeep.copy(alpha = 0.7f) else TextMuted,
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

        if (state.isCompleted) {
            SoloWinDialog(
                state = state,
                onNewPuzzle = { onSelectDifficulty(state.difficulty) },
                onBack = onBack
            )
        }
    }
}

@Composable
private fun SoloBoardGrid(
    state: SoloSudokuState,
    selectedValue: Int?,
    onCellTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF100B24),
        border = BorderStroke(2.dp, VioletPrimary.copy(alpha = 0.45f)),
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
                            val cell = state.board[r][c]
                            val isSelected = state.selectedRow == r && state.selectedCol == c
                            val isPeer = !isSelected && state.selectedRow != null && state.selectedCol != null &&
                                (state.selectedRow == r || state.selectedCol == c ||
                                    ((state.selectedRow / 3 == r / 3) && (state.selectedCol / 3 == c / 3)))
                            val isSameNumber = !isSelected && selectedValue != null && cell.value == selectedValue

                            SoloCellBox(
                                cell = cell,
                                isSelected = isSelected,
                                isPeer = isPeer,
                                isSameNumber = isSameNumber,
                                onTap = { onCellTap(r, c) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                        }
                    }
                }
            }

            // Razor-sharp 1x1 cell lines & bold 3x3 subgrid lines drawn cleanly over top
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stepX = size.width / 9f
                val stepY = size.height / 9f

                for (i in 1..8) {
                    val isBoxLine = i % 3 == 0
                    val strokeW = if (isBoxLine) 2.2.dp.toPx() else 0.7.dp.toPx()
                    val lineColor = if (isBoxLine) VioletPrimary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.09f)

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
private fun SoloCellBox(
    cell: SoloSudokuCell,
    isSelected: Boolean,
    isPeer: Boolean,
    isSameNumber: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isSelected -> VioletPrimary.copy(alpha = 0.34f)
        cell.isError -> ErrorRose.copy(alpha = 0.22f)
        isSameNumber -> SkyAccent.copy(alpha = 0.22f)
        isPeer -> VioletPrimary.copy(alpha = 0.10f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .background(bg)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        if (cell.value != 0) {
            Text(
                text = "${cell.value}",
                color = when {
                    cell.isError -> ErrorRose
                    cell.isGiven -> TextWhite
                    else -> SkyAccent
                },
                fontSize = 20.sp,
                fontWeight = if (cell.isGiven) FontWeight.Bold else FontWeight.ExtraBold
            )
        } else if (cell.notes.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                for (nr in 0..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (nc in 0..2) {
                            val d = nr * 3 + nc + 1
                            Text(
                                text = if (d in cell.notes) "$d" else " ",
                                color = TextMuted,
                                fontSize = 8.sp,
                                lineHeight = 8.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoloToolButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.alpha(if (enabled) 1f else 0.38f)
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = if (active) VioletPrimary else GlassSurface,
            border = BorderStroke(1.dp, if (active) VioletPrimary else GlassBorder),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) BgDeep else TextWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            text = label,
            color = if (active) VioletPrimary else TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SoloWinDialog(
    state: SoloSudokuState,
    onNewPuzzle: () -> Unit,
    onBack: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = GlassSurface,
            border = BorderStroke(1.5.dp, VioletPrimary.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(VioletPrimary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = VioletPrimary, modifier = Modifier.size(28.dp))
                }
                Text(
                    text = tr(
                        "Puzzle Solved!",
                        "Bulmaca Çözüldü!",
                        "Rätsel gelöst!",
                        "Grille résolue !",
                        "¡Rompecabezas resuelto!",
                        "谜题已解开！"
                    ),
                    color = TextWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                val mistakesLabel = tr(
                    "${state.mistakes} mistakes",
                    "${state.mistakes} hata",
                    "${state.mistakes} Fehler",
                    "${state.mistakes} erreurs",
                    "${state.mistakes} errores",
                    "${state.mistakes} 次失误"
                )
                Text(
                    text = "${state.difficulty.uiLabel()} • ${formatClock(state.elapsedSeconds)} • $mistakesLabel",
                    color = TextMuted,
                    fontSize = 13.5.sp
                )
                Button(
                    onClick = onNewPuzzle,
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = BgDeep),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("New Puzzle", "Yeni Bulmaca", "Neues Rätsel", "Nouvelle grille", "Nuevo tablero", "新谜题"),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                OutlinedButton(
                    onClick = onBack,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("Back to Menu", "Menüye Dön", "Zurück zum Menü", "Retour au menu", "Volver al menú", "返回菜单"),
                        color = TextMuted
                    )
                }
            }
        }
    }
}

private fun formatClock(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

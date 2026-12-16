package com.minesweeper.app.ui

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airplanemodegames.ads.AdManager
import com.airplanemodegames.i18n.tr
import com.minesweeper.app.game.Cell
import com.minesweeper.app.game.DifficultyPreset
import com.minesweeper.app.game.GameConfig
import com.minesweeper.app.game.GameState
import com.minesweeper.app.game.GameStatus
import com.minesweeper.app.game.MinesweeperViewModel
import com.minesweeper.app.ui.theme.LocalBoardColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinesweeperScreen(
    initialPreset: DifficultyPreset = DifficultyPreset.BEGINNER,
    onBack: (() -> Unit)? = null,
    viewModel: MinesweeperViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }
    var zoomScale by rememberSaveable { mutableFloatStateOf(1f) }
    var isPressingBoard by remember { mutableStateOf(false) }
    var transientMood by remember { mutableStateOf<FaceMood?>(null) }
    var reactionCounter by remember { mutableIntStateOf(0) }
    var initializedPreset by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(initialPreset) {
        if (!initializedPreset) {
            initializedPreset = true
            viewModel.selectPreset(initialPreset)
        }
    }

    LaunchedEffect(reactionCounter) {
        if (transientMood != null) {
            delay(420L)
            transientMood = null
        }
    }

    val faceMood = when {
        state.status == GameStatus.WON -> FaceMood.WON
        state.status == GameStatus.LOST -> FaceMood.LOST
        isPressingBoard -> FaceMood.NERVOUS
        transientMood != null -> transientMood!!
        else -> FaceMood.IDLE
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                ),
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = { onBack?.invoke() ?: (context as? Activity)?.finish() },
                        modifier = Modifier.padding(start = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Back", "Geri", "Zurück", "Retour", "Atrás", "返回"),
                        )
                    }
                },
                title = {
                    Text(
                        text = tr("Minesweeper", "Mayın Tarlası", "Minesweeper", "Démineur", "Buscaminas", "扫雷"),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    )
                },
                actions = {
                    FilledTonalIconButton(
                        onClick = { showCustomDialog = true },
                        modifier = Modifier.padding(end = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = tr("Custom board", "Özel tahta", "Eigenes Feld", "Grille personnalisée", "Tablero personalizado", "自定义棋盘"),
                        )
                    }
                },
            )
        },
        bottomBar = {
            BottomControlBar(
                flagMode = state.flagMode,
                zoomScale = zoomScale,
                onFlagModeChange = { viewModel.setFlagMode(it) },
                onZoomOut = { zoomScale = (zoomScale - 0.2f).coerceAtLeast(0.6f) },
                onZoomReset = { zoomScale = 1f },
                onZoomIn = { zoomScale = (zoomScale + 0.2f).coerceAtMost(2.0f) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DifficultySelectorRow(
                selectedPreset = state.config.preset,
                onPresetSelected = { preset ->
                    if (preset == DifficultyPreset.CUSTOM) {
                        showCustomDialog = true
                    } else {
                        zoomScale = 1f
                        viewModel.selectPreset(preset)
                    }
                },
            )

            Spacer(modifier = Modifier.height(8.dp))

            StatusHudCard(
                remainingMines = state.remainingMines,
                elapsedSeconds = state.elapsedSeconds,
                faceMood = faceMood,
                onRestart = {
                    transientMood = null
                    viewModel.restartGame()
                },
            )

            val rewardedReady by AdManager.isRewardedReady.collectAsState()
            AnimatedVisibility(visible = state.status == GameStatus.WON || state.status == GameStatus.LOST) {
                GameOutcomeBanner(
                    status = state.status,
                    elapsedSeconds = state.elapsedSeconds,
                    canRevive = state.status == GameStatus.LOST && !state.secondChanceUsed && rewardedReady,
                    onRevive = {
                        val act = context as? Activity
                        if (act != null) {
                            AdManager.showRewardedAd(
                                activity = act,
                                onRewardEarned = { _, _ ->
                                    transientMood = null
                                    viewModel.useSecondChance()
                                }
                            )
                        }
                    },
                    onPlayAgain = {
                        AdManager.onMatchCompleted(context as? Activity) {
                            viewModel.restartGame()
                        }
                    },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            MinesweeperBoard(
                state = state,
                zoomScale = zoomScale,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                onPressChanged = { pressed -> isPressingBoard = pressed },
                onCellTap = { r, c ->
                    if (state.flagMode) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        transientMood = FaceMood.SNEAKY_FLAG
                    } else {
                        transientMood = FaceMood.SURPRISED
                    }
                    reactionCounter++
                    viewModel.onCellTap(r, c)
                },
                onCellLongPress = { r, c ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    transientMood = FaceMood.SNEAKY_FLAG
                    reactionCounter++
                    viewModel.onCellLongPress(r, c)
                },
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showCustomDialog) {
        CustomDifficultyDialog(
            initialConfig = state.config,
            onDismiss = { showCustomDialog = false },
            onConfirm = { rows, cols, mines ->
                showCustomDialog = false
                zoomScale = 1f
                viewModel.startCustomGame(rows, cols, mines)
            },
        )
    }
}

@Composable
private fun DifficultySelectorRow(
    selectedPreset: DifficultyPreset,
    onPresetSelected: (DifficultyPreset) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        DifficultyPreset.entries.forEach { preset ->
            val selected = selectedPreset == preset
            val bgColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                animationSpec = tween(180),
                label = "presetBg",
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(180),
                label = "presetContent",
            )
            val borderColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }

            Surface(
                onClick = { onPresetSelected(preset) },
                shape = RoundedCornerShape(50),
                color = bgColor,
                contentColor = contentColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = if (selected) 2.dp else 0.dp,
            ) {
                Text(
                    text = preset.uiName(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusHudCard(
    remainingMines: Int,
    elapsedSeconds: Int,
    faceMood: FaceMood,
    onRestart: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HudCounter(
                icon = Icons.Rounded.Flag,
                iconTint = LocalBoardColors.current.flagColor,
                text = remainingMines.toString().padStart(2, '0'),
                contentDescription = tr("Remaining mines", "Kalan mayın", "Verbleibende Minen", "Mines restantes", "Minas restantes", "剩余地雷"),
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
            ) {
                Box(modifier = Modifier.padding(4.dp)) {
                    AnimatedGameFace(
                        mood = faceMood,
                        onClick = onRestart,
                    )
                }
            }

            HudCounter(
                icon = Icons.Rounded.Timer,
                iconTint = Color(0xFF38BDF8),
                text = formatTime(elapsedSeconds),
                contentDescription = tr("Elapsed time", "Geçen süre", "Verstrichene Zeit", "Temps écoulé", "Tiempo transcurrido", "已用时间"),
            )
        }
    }
}

@Composable
private fun HudCounter(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    text: String,
    contentDescription: String,
) {
    val boardColors = LocalBoardColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = boardColors.hudCounterBackground,
        border = BorderStroke(1.dp, boardColors.hudCounterBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = Color(0xFFF8FAFC),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
            )
        }
    }
}

@Composable
private fun GameOutcomeBanner(
    status: GameStatus,
    elapsedSeconds: Int,
    canRevive: Boolean = false,
    onRevive: () -> Unit = {},
    onPlayAgain: () -> Unit,
) {
    val boardColors = LocalBoardColors.current
    val isWin = status == GameStatus.WON
    val containerColor = if (isWin) boardColors.wonBannerContainer else MaterialTheme.colorScheme.errorContainer
    val borderColor = if (isWin) boardColors.wonBannerBorder else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
    val contentColor = if (isWin) boardColors.wonBannerContent else MaterialTheme.colorScheme.onErrorContainer

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = contentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isWin) Icons.Rounded.EmojiEvents else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isWin) {
                            tr("Board Cleared!", "Tahta Temizlendi!", "Feld geräumt!", "Grille nettoyée !", "¡Tablero despejado!", "排雷成功！")
                        } else {
                            tr("Boom! Mine Hit", "Bum! Mayına Bastın", "Bumm! Mine getroffen", "Boum ! Mine touchée", "¡Bum! Pisaste una mina", "轰！踩中地雷")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                    )
                    val formattedTime = formatTime(elapsedSeconds)
                    Text(
                        text = if (isWin) {
                            tr(
                                "Finished in $formattedTime",
                                "Süre: $formattedTime",
                                "Gelöst in $formattedTime",
                                "Terminé en $formattedTime",
                                "Completado en $formattedTime",
                                "用时 $formattedTime"
                            )
                        } else {
                            tr(
                                "Better luck next round",
                                "Bir dahaki sefere bol şans",
                                "Viel Glück beim nächsten Versuch",
                                "Meilleure chance au prochain tour",
                                "Más suerte en la próxima ronda",
                                "下次好运，再接再厉"
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.85f),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (canRevive) {
                    Button(
                        onClick = onRevive,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            tr("Revive (Ad)", "Devam (Reklam)", "Weiter (Ad)", "Continuer (Pub)", "Seguir (Ad)", "复活 (广告)"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        tr("Play Again", "Tekrar Oyna", "Nochmal spielen", "Rejouer", "Jugar de nuevo", "再来一局"),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MinesweeperBoard(
    state: GameState,
    zoomScale: Float,
    modifier: Modifier = Modifier,
    onPressChanged: (Boolean) -> Unit,
    onCellTap: (Int, Int) -> Unit,
    onCellLongPress: (Int, Int) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val spacing = 3.dp
        val fitTileWidth = (maxWidth - spacing * (state.config.cols + 1)) / state.config.cols
        val baseTileSize = fitTileWidth.coerceIn(32.dp, 46.dp)
        val tileSize = (baseTileSize * zoomScale).coerceIn(22.dp, 68.dp)

        val hScroll = rememberScrollState()
        val vScroll = rememberScrollState()

        val boardColors = LocalBoardColors.current
        Surface(
            modifier = Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val anyPressed = event.changes.any { it.pressed }
                        onPressChanged(anyPressed)
                    }
                }
            },
            shape = RoundedCornerShape(18.dp),
            color = boardColors.boardTrayBackground,
            border = BorderStroke(1.5.dp, boardColors.boardTrayBorder),
            shadowElevation = 4.dp,
        ) {
            Box(
                modifier = Modifier
                    .horizontalScroll(hScroll)
                    .verticalScroll(vScroll)
                    .padding(8.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                    state.board.forEach { rowCells ->
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                            rowCells.forEach { cell ->
                                MineCellTile(
                                    cell = cell,
                                    gameStatus = state.status,
                                    size = tileSize,
                                    onTap = { onCellTap(cell.row, cell.col) },
                                    onLongPress = { onCellLongPress(cell.row, cell.col) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MineCellTile(
    cell: Cell,
    gameStatus: GameStatus,
    size: Dp,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val boardColors = LocalBoardColors.current
    val isWrongFlag = gameStatus == GameStatus.LOST && cell.isFlagged && !cell.isMine
    val isEvenChecker = (cell.row + cell.col) % 2 == 0
    val cornerRadius = (size.value * 0.22f).coerceIn(4f, 10f).dp

    val tileScale by animateFloatAsState(
        targetValue = if (cell.isRevealed) 1f else 0.98f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "tileScale",
    )

    val flagScale by animateFloatAsState(
        targetValue = if (cell.isFlagged) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "flagScale",
    )

    val revealedColor = if (isEvenChecker) boardColors.revealedTileEven else boardColors.revealedTileOdd

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .then(
                when {
                    cell.isExploded -> Modifier.background(
                        Brush.radialGradient(
                            colors = listOf(boardColors.explodedGlow, boardColors.explodedTile),
                        ),
                    )
                    isWrongFlag -> Modifier
                        .background(boardColors.wrongFlagBackground)
                        .border(1.dp, boardColors.flagColor.copy(alpha = 0.5f), RoundedCornerShape(cornerRadius))
                    cell.isRevealed -> Modifier
                        .background(revealedColor)
                        .border(0.75.dp, boardColors.revealedTileBorder, RoundedCornerShape(cornerRadius))
                    else -> Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(boardColors.hiddenTileTop, boardColors.hiddenTileBottom),
                        ),
                    )
                },
            )
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Tactile 3D keycap bevel for unrevealed tiles
        if (!cell.isRevealed && !isWrongFlag) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rPx = cornerRadius.toPx()
                val stroke = (this.size.minDimension * 0.06f).coerceIn(1.2f, 2.5f)
                // Bottom/outer shadow lip
                drawRoundRect(
                    color = boardColors.hiddenTileShadow.copy(alpha = 0.55f),
                    topLeft = Offset(0.5f, 0.5f),
                    size = Size(this.size.width - 1f, this.size.height - 1f),
                    cornerRadius = CornerRadius(rPx, rPx),
                    style = Stroke(width = stroke),
                )
                // Top-left inner highlight
                drawLine(
                    color = boardColors.hiddenTileHighlight.copy(alpha = 0.7f),
                    start = Offset(rPx * 0.75f, stroke * 0.7f),
                    end = Offset(this.size.width - rPx * 0.75f, stroke * 0.7f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }

        when {
            isWrongFlag -> {
                WrongFlagGraphic(
                    flagColor = boardColors.flagColor,
                    poleColor = boardColors.flagPoleColor,
                    modifier = Modifier.size(size * 0.68f),
                )
            }
            cell.isFlagged -> {
                FlagGraphic(
                    flagColor = boardColors.flagColor,
                    poleColor = boardColors.flagPoleColor,
                    modifier = Modifier
                        .size(size * 0.64f)
                        .graphicsLayer {
                            scaleX = flagScale
                            scaleY = flagScale
                        },
                )
            }
            cell.isRevealed && cell.isMine -> {
                MineGraphic(
                    mineColor = if (cell.isExploded) Color.White else boardColors.mineColor,
                    highlightColor = if (cell.isExploded) Color.White.copy(alpha = 0.8f) else boardColors.mineHighlight,
                    modifier = Modifier.size(size * 0.66f),
                )
            }
            cell.isRevealed && cell.adjacentMines > 0 -> {
                val colorIndex = (cell.adjacentMines - 1).coerceIn(0, boardColors.numberColors.lastIndex)
                Text(
                    text = cell.adjacentMines.toString(),
                    color = boardColors.numberColors[colorIndex],
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.50f).sp,
                )
            }
        }
    }
}

@Composable
private fun MineGraphic(
    mineColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val bodyR = minOf(w, h) * 0.27f
        val spikeOuter = minOf(w, h) * 0.44f
        val spikeStroke = (minOf(w, h) * 0.085f).coerceAtLeast(1.5f)

        // 8 naval mine spikes
        for (i in 0 until 8) {
            val angle = i * (Math.PI / 4.0)
            val cosA = kotlin.math.cos(angle).toFloat()
            val sinA = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = mineColor,
                start = Offset(cx + cosA * (bodyR * 0.7f), cy + sinA * (bodyR * 0.7f)),
                end = Offset(cx + cosA * spikeOuter, cy + sinA * spikeOuter),
                strokeWidth = spikeStroke,
                cap = StrokeCap.Round,
            )
        }

        // Core sphere
        drawCircle(
            color = mineColor,
            radius = bodyR,
            center = Offset(cx, cy),
        )

        // Specular glint
        drawCircle(
            color = highlightColor.copy(alpha = 0.75f),
            radius = bodyR * 0.28f,
            center = Offset(cx - bodyR * 0.34f, cy - bodyR * 0.34f),
        )
    }
}

@Composable
private fun FlagGraphic(
    flagColor: Color,
    poleColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val poleX = w * 0.30f
        val topY = h * 0.14f
        val bottomY = h * 0.84f
        val stroke = (minOf(w, h) * 0.09f).coerceAtLeast(1.5f)

        // Base
        drawLine(
            color = poleColor,
            start = Offset(w * 0.18f, bottomY),
            end = Offset(w * 0.62f, bottomY),
            strokeWidth = stroke * 1.15f,
            cap = StrokeCap.Round,
        )
        // Pole
        drawLine(
            color = poleColor,
            start = Offset(poleX, topY),
            end = Offset(poleX, bottomY),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        // Pennant
        val pennant = Path().apply {
            moveTo(poleX + stroke * 0.3f, topY)
            lineTo(w * 0.86f, h * 0.32f)
            lineTo(poleX + stroke * 0.3f, h * 0.54f)
            close()
        }
        drawPath(path = pennant, color = flagColor)
    }
}

@Composable
private fun WrongFlagGraphic(
    flagColor: Color,
    poleColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        FlagGraphic(
            flagColor = flagColor.copy(alpha = 0.45f),
            poleColor = poleColor.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxSize(0.88f),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = size.minDimension * 0.14f
            val stroke = (size.minDimension * 0.12f).coerceAtLeast(2f)
            drawLine(
                color = flagColor,
                start = Offset(pad, pad),
                end = Offset(size.width - pad, size.height - pad),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = flagColor,
                start = Offset(size.width - pad, pad),
                end = Offset(pad, size.height - pad),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun BottomControlBar(
    flagMode: Boolean,
    zoomScale: Float,
    onFlagModeChange: (Boolean) -> Unit,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    onZoomIn: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Sleek Dig / Flag pill toggle
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    ModePillOption(
                        selected = !flagMode,
                        label = tr("Dig", "Kaz", "Aufdecken", "Creuser", "Abrir", "翻开"),
                        icon = Icons.Rounded.TouchApp,
                        activeColor = MaterialTheme.colorScheme.primary,
                        onClick = { onFlagModeChange(false) },
                    )
                    ModePillOption(
                        selected = flagMode,
                        label = tr("Flag", "Bayrak", "Flagge", "Drapeau", "Bandera", "插旗"),
                        icon = Icons.Rounded.Flag,
                        activeColor = LocalBoardColors.current.flagColor,
                        onClick = { onFlagModeChange(true) },
                    )
                }
            }

            // Compact zoom pill
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    IconButton(
                        onClick = onZoomOut,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Remove,
                            contentDescription = tr("Zoom out", "Uzaklaştır", "Verkleinern", "Dézoomer", "Alejar", "缩小"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "${(zoomScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onZoomReset)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                    IconButton(
                        onClick = onZoomIn,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = tr("Zoom in", "Yakınlaştır", "Vergrößern", "Zoomer", "Acercar", "放大"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePillOption(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeColor: Color,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeColor else Color.Transparent,
        animationSpec = tween(180),
        label = "modeBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "modeContent",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bgColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun CustomDifficultyDialog(
    initialConfig: GameConfig,
    onDismiss: () -> Unit,
    onConfirm: (rows: Int, cols: Int, mines: Int) -> Unit,
) {
    var rows by remember { mutableIntStateOf(initialConfig.rows.coerceIn(GameConfig.MIN_ROWS, GameConfig.MAX_ROWS)) }
    var cols by remember { mutableIntStateOf(initialConfig.cols.coerceIn(GameConfig.MIN_COLS, GameConfig.MAX_COLS)) }
    val maxMines = GameConfig.maxMinesFor(rows, cols).coerceAtMost((rows * cols * 0.6f).roundToInt().coerceAtLeast(1))
    var mines by remember { mutableIntStateOf(initialConfig.mines.coerceIn(1, maxMines)) }
    if (mines > maxMines) {
        mines = maxMines
    }

    val densityPercent = ((mines.toFloat() / (rows * cols)) * 100f).roundToInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Custom Board", "Özel Tahta", "Eigenes Feld", "Grille personnalisée", "Tablero personalizado", "自定义棋盘")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SliderSetting(
                    label = tr("Rows: $rows", "Satır: $rows", "Zeilen: $rows", "Lignes : $rows", "Filas: $rows", "行数：$rows"),
                    value = rows.toFloat(),
                    range = GameConfig.MIN_ROWS.toFloat()..GameConfig.MAX_ROWS.toFloat(),
                    onValueChange = { rows = it.roundToInt() },
                )
                SliderSetting(
                    label = tr("Columns: $cols", "Sütun: $cols", "Spalten: $cols", "Colonnes : $cols", "Columnas: $cols", "列数：$cols"),
                    value = cols.toFloat(),
                    range = GameConfig.MIN_COLS.toFloat()..GameConfig.MAX_COLS.toFloat(),
                    onValueChange = { cols = it.roundToInt() },
                )
                SliderSetting(
                    label = tr(
                        "Mines: $mines ($densityPercent%)",
                        "Mayın: $mines (%$densityPercent)",
                        "Minen: $mines ($densityPercent%)",
                        "Mines : $mines ($densityPercent%)",
                        "Minas: $mines ($densityPercent%)",
                        "地雷：$mines ($densityPercent%)"
                    ),
                    value = mines.toFloat(),
                    range = 1f..maxMines.toFloat(),
                    onValueChange = { mines = it.roundToInt() },
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(rows, cols, mines) }) {
                Text(tr("Start", "Başlat", "Starten", "Démarrer", "Iniciar", "开始"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "İptal", "Abbrechen", "Annuler", "Cancelar", "取消"))
            }
        },
    )
}

@Composable
private fun SliderSetting(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}

private fun formatTime(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}

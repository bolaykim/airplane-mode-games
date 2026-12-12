package com.tavla.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airplanemodegames.i18n.AppLanguage
import com.airplanemodegames.i18n.rememberAppLanguage
import com.airplanemodegames.i18n.tr
import com.tavla.game.model.BAR_POINT
import com.tavla.game.model.BEAR_OFF_POINT
import com.tavla.game.model.CheckerColor
import com.tavla.game.model.CompoundMoveOption
import com.tavla.game.model.DiceRollInfo
import com.tavla.game.model.PlayerGameView
import kotlin.math.abs

private val FrameDark = Color(0xFF281510)
private val FieldTop = Color(0xFFF3E5CD)
private val FieldMid = Color(0xFFFAF0DE)
private val PointRed = Color(0xFFA62B2B)
private val PointEspresso = Color(0xFF3E241C)
private val AccentAmber = Color(0xFFFB923C)
private val AccentEmerald = Color(0xFF10B981)
private val DangerRose = Color(0xFFF43F5E)

@Composable
fun TavlaWoodenBoard(
    view: PlayerGameView,
    selectedPoint: Int?,
    flipForBlackPlayer: Boolean,
    onLocationTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val topLeftPoints = if (flipForBlackPlayer) listOf(12, 11, 10, 9, 8, 7) else listOf(13, 14, 15, 16, 17, 18)
    val topRightPoints = if (flipForBlackPlayer) listOf(6, 5, 4, 3, 2, 1) else listOf(19, 20, 21, 22, 23, 24)
    val bottomLeftPoints = if (flipForBlackPlayer) listOf(13, 14, 15, 16, 17, 18) else listOf(12, 11, 10, 9, 8, 7)
    val bottomRightPoints = if (flipForBlackPlayer) listOf(19, 20, 21, 22, 23, 24) else listOf(6, 5, 4, 3, 2, 1)

    val legalSources = view.legalSteps.map { it.fromPoint }.toSet()
    val destinationMap: Map<Int, CompoundMoveOption> = if (selectedPoint != null) {
        val compoundForSource = view.compoundMoves.filter { it.fromPoint == selectedPoint }
        if (compoundForSource.isNotEmpty()) {
            compoundForSource.associateBy { it.toPoint }
        } else {
            view.legalSteps
                .filter { it.fromPoint == selectedPoint }
                .associate { step ->
                    step.toPoint to CompoundMoveOption(
                        fromPoint = step.fromPoint,
                        toPoint = step.toPoint,
                        steps = listOf(step),
                        diceUsed = listOf(step.dieUsed),
                        hitsAnyBlot = step.hitsBlot
                    )
                }
        }
    } else {
        emptyMap()
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = FrameDark,
        border = BorderStroke(1.5.dp, Color(0xFF6B3A2A)),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(FieldTop, FieldMid, FieldTop)))
                    .border(1.dp, Color(0xFF4A271B), RoundedCornerShape(14.dp))
            ) {
                QuadrantHalf(
                    topPoints = topLeftPoints,
                    bottomPoints = bottomLeftPoints,
                    pointsState = view.points,
                    selectedPoint = selectedPoint,
                    legalSources = legalSources,
                    destinationMap = destinationMap,
                    onPointTap = onLocationTap,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                CenterBarColumn(
                    whiteBar = view.whiteBar,
                    blackBar = view.blackBar,
                    isBarSelected = selectedPoint == BAR_POINT,
                    hasLegalBarEntry = BAR_POINT in legalSources,
                    flipForBlackPlayer = flipForBlackPlayer,
                    onBarTap = { onLocationTap(BAR_POINT) },
                    modifier = Modifier
                        .width(28.dp)
                        .fillMaxHeight()
                )

                QuadrantHalf(
                    topPoints = topRightPoints,
                    bottomPoints = bottomRightPoints,
                    pointsState = view.points,
                    selectedPoint = selectedPoint,
                    legalSources = legalSources,
                    destinationMap = destinationMap,
                    onPointTap = onLocationTap,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            val bearOffOption = destinationMap[BEAR_OFF_POINT]
            BearOffSideTray(
                whiteBorneOff = view.whiteBorneOff,
                blackBorneOff = view.blackBorneOff,
                activeColor = CheckerColor.forSeat(view.currentTurnSeat),
                flipForBlackPlayer = flipForBlackPlayer,
                bearOffOption = bearOffOption,
                onBearOffTap = { onLocationTap(BEAR_OFF_POINT) },
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun QuadrantHalf(
    topPoints: List<Int>,
    bottomPoints: List<Int>,
    pointsState: List<Int>,
    selectedPoint: Int?,
    legalSources: Set<Int>,
    destinationMap: Map<Int, CompoundMoveOption>,
    onPointTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 3.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            topPoints.forEach { pt ->
                PointColumn(
                    pointNumber = pt,
                    rawCount = pointsState[pt - 1],
                    isTopRow = true,
                    isSelected = selectedPoint == pt,
                    isMovableSource = selectedPoint == null && pt in legalSources,
                    targetOption = destinationMap[pt],
                    onTap = { onPointTap(pt) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            bottomPoints.forEach { pt ->
                PointColumn(
                    pointNumber = pt,
                    rawCount = pointsState[pt - 1],
                    isTopRow = false,
                    isSelected = selectedPoint == pt,
                    isMovableSource = selectedPoint == null && pt in legalSources,
                    targetOption = destinationMap[pt],
                    onTap = { onPointTap(pt) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun PointColumn(
    pointNumber: Int,
    rawCount: Int,
    isTopRow: Boolean,
    isSelected: Boolean,
    isMovableSource: Boolean,
    targetOption: CompoundMoveOption?,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val checkerCount = abs(rawCount)
    val checkerColor = when {
        rawCount > 0 -> CheckerColor.WHITE
        rawCount < 0 -> CheckerColor.BLACK
        else -> null
    }
    val triangleBaseColor = if (pointNumber % 2 == 0) PointRed else PointEspresso
    val isTarget = targetOption != null
    val isHitTarget = targetOption?.hitsAnyBlot == true

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    isSelected -> AccentAmber.copy(alpha = 0.22f)
                    isHitTarget -> DangerRose.copy(alpha = 0.18f)
                    isTarget -> AccentEmerald.copy(alpha = 0.18f)
                    else -> Color.Transparent
                }
            )
            .clickable(onClick = onTap)
    ) {
        // Smooth needle-tip triangle without ugly top/bottom padding gap
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padX = w * 0.08f
            val path = Path().apply {
                if (isTopRow) {
                    moveTo(padX, 0f)
                    lineTo(w - padX, 0f)
                    lineTo(w * 0.5f, h * 0.88f)
                } else {
                    moveTo(padX, h)
                    lineTo(w - padX, h)
                    lineTo(w * 0.5f, h * 0.12f)
                }
                close()
            }
            drawPath(path = path, color = triangleBaseColor)

            if (isTarget || isSelected) {
                drawPath(
                    path = path,
                    color = when {
                        isSelected -> AccentAmber
                        isHitTarget -> DangerRose
                        else -> AccentEmerald
                    },
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        // Checker Stack
        if (checkerColor != null && checkerCount > 0) {
            val visibleDiscs = checkerCount.coerceAtMost(5)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(if (isTopRow) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((-4).dp)
            ) {
                for (i in 0 until visibleDiscs) {
                    val isTipChecker = if (isTopRow) (i == visibleDiscs - 1) else (i == 0)
                    val badge = if (isTipChecker && checkerCount > 5) "$checkerCount" else null
                    TavlaCheckerDisc(
                        color = checkerColor,
                        size = 25.dp,
                        highlightRing = isTipChecker && (isSelected || isMovableSource),
                        brightSelected = isTipChecker && isSelected,
                        countBadge = badge
                    )
                }
            }
        }

        // Sleek circular destination indicator dot/badge
        if (targetOption != null) {
            val dotColor = if (isHitTarget) DangerRose else AccentEmerald
            Surface(
                shape = CircleShape,
                color = dotColor,
                border = BorderStroke(1.5.dp, Color.White),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(if (isTopRow) Alignment.BottomCenter else Alignment.TopCenter)
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = targetOption.badgeLabel,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun CenterBarColumn(
    whiteBar: Int,
    blackBar: Int,
    isBarSelected: Boolean,
    hasLegalBarEntry: Boolean,
    flipForBlackPlayer: Boolean,
    onBarTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topBarColor = if (flipForBlackPlayer) CheckerColor.WHITE else CheckerColor.BLACK
    val topBarCount = if (flipForBlackPlayer) whiteBar else blackBar
    val bottomBarColor = if (flipForBlackPlayer) CheckerColor.BLACK else CheckerColor.WHITE
    val bottomBarCount = if (flipForBlackPlayer) blackBar else whiteBar

    Column(
        modifier = modifier
            .background(FrameDark)
            .clickable(onClick = onBarTap)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (topBarCount > 0) {
                TavlaCheckerDisc(
                    color = topBarColor,
                    size = 23.dp,
                    highlightRing = isBarSelected,
                    brightSelected = isBarSelected,
                    countBadge = if (topBarCount > 1) "$topBarCount" else null
                )
            }
        }

        // Minimal brass hinge pin
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(22.dp)
                .clip(CircleShape)
                .background(Color(0xFFD97706).copy(alpha = 0.45f))
        )

        Box(contentAlignment = Alignment.Center) {
            if (bottomBarCount > 0) {
                TavlaCheckerDisc(
                    color = bottomBarColor,
                    size = 23.dp,
                    highlightRing = isBarSelected || hasLegalBarEntry,
                    brightSelected = isBarSelected,
                    countBadge = if (bottomBarCount > 1) "$bottomBarCount" else null
                )
            }
        }
    }
}

@Composable
private fun BearOffSideTray(
    whiteBorneOff: Int,
    blackBorneOff: Int,
    activeColor: CheckerColor,
    flipForBlackPlayer: Boolean,
    bearOffOption: CompoundMoveOption?,
    onBearOffTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topColor = if (flipForBlackPlayer) CheckerColor.WHITE else CheckerColor.BLACK
    val topOff = if (flipForBlackPlayer) whiteBorneOff else blackBorneOff
    val bottomColor = if (flipForBlackPlayer) CheckerColor.BLACK else CheckerColor.WHITE
    val bottomOff = if (flipForBlackPlayer) blackBorneOff else whiteBorneOff

    val highlightTop = bearOffOption != null && activeColor == topColor
    val highlightBottom = bearOffOption != null && activeColor == bottomColor

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1C0E0B))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .clickable(enabled = bearOffOption != null, onClick = onBearOffTap)
            .padding(3.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BearOffHalfTrough(
            color = topColor,
            count = topOff,
            highlightOption = if (highlightTop) bearOffOption else null,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
        BearOffHalfTrough(
            color = bottomColor,
            count = bottomOff,
            highlightOption = if (highlightBottom) bearOffOption else null,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

@Composable
private fun BearOffHalfTrough(
    color: CheckerColor,
    count: Int,
    highlightOption: CompoundMoveOption?,
    modifier: Modifier = Modifier
) {
    val isHighlighted = highlightOption != null
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (isHighlighted) AccentEmerald.copy(alpha = 0.25f) else Color(0xFF140907))
            .border(
                width = if (isHighlighted) 1.5.dp else 0.dp,
                color = if (isHighlighted) AccentEmerald else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .padding(vertical = 5.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$count",
            color = if (isHighlighted) AccentEmerald else Color(0xFFA8A29E),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(1.5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val chipFill = if (color == CheckerColor.WHITE) Color(0xFFFFFBEB) else Color(0xFF334155)
            repeat(count.coerceAtMost(15)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(4.dp)
                        .background(chipFill, CircleShape)
                )
            }
        }

        if (highlightOption != null) {
            Surface(shape = CircleShape, color = AccentEmerald) {
                Text(
                    text = tr("OUT", "ÇIK", "AUS", "SORT", "SAL", "收棋"),
                    color = Color.White,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
fun TavlaCheckerDisc(
    color: CheckerColor,
    size: Dp = 25.dp,
    highlightRing: Boolean = false,
    brightSelected: Boolean = false,
    countBadge: String? = null
) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(3.dp, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(r, r)

            if (color == CheckerColor.WHITE) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFE5D7BE)),
                        center = Offset(r * 0.7f, r * 0.7f),
                        radius = r * 1.3f
                    ),
                    radius = r,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFC4B193),
                    radius = r * 0.62f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF475569), Color(0xFF0F172A)),
                        center = Offset(r * 0.7f, r * 0.7f),
                        radius = r * 1.3f
                    ),
                    radius = r,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF64748B).copy(alpha = 0.45f),
                    radius = r * 0.62f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            val ringColor = when {
                brightSelected -> AccentEmerald
                highlightRing -> AccentAmber
                color == CheckerColor.WHITE -> Color(0xFFD1BFA3)
                else -> Color(0xFF334155)
            }
            drawCircle(
                color = ringColor,
                radius = r - 1.dp.toPx(),
                center = center,
                style = Stroke(width = if (brightSelected || highlightRing) 2.dp.toPx() else 1.dp.toPx())
            )
        }

        if (countBadge != null) {
            Text(
                text = countBadge,
                color = if (color == CheckerColor.WHITE) Color(0xFF1E293B) else Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
fun DicePairDisplay(
    diceRoll: DiceRollInfo,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (diceRoll.isDoubles) {
            val totalUsed = diceRoll.usedDice.size
            repeat(4) { idx ->
                SingleTavlaDie(
                    value = diceRoll.die1,
                    size = 32.dp,
                    isUsed = idx < totalUsed
                )
            }
        } else {
            val usedCopy = diceRoll.usedDice.toMutableList()
            val d1Used = usedCopy.remove(diceRoll.die1)
            val d2Used = usedCopy.remove(diceRoll.die2)
            SingleTavlaDie(value = diceRoll.die1, size = 36.dp, isUsed = d1Used)
            SingleTavlaDie(value = diceRoll.die2, size = 36.dp, isUsed = d2Used)
        }

        if (!diceRoll.isDoubles) {
            val lang = rememberAppLanguage()
            val calloutText = if (lang == AppLanguage.TURKISH) {
                diceRoll.turkishCallout
            } else {
                diceRoll.localizedCallout(lang)
            }
            val remJoined = diceRoll.remainingDice.joinToString("·")
            val remainingText = if (diceRoll.remainingDice.isEmpty()) {
                tr("Done", "Tamam", "Fertig", "Fini", "Listo", "完成")
            } else {
                tr(
                    "Left: $remJoined",
                    "Kalan: $remJoined",
                    "Übrig: $remJoined",
                    "Reste : $remJoined",
                    "Queda: $remJoined",
                    "剩余: $remJoined"
                )
            }
            Column {
                Text(
                    text = calloutText,
                    color = Color(0xFFFBBF24),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = remainingText,
                    color = Color(0xFFA8A29E),
                    fontSize = 10.5.sp
                )
            }
        }
    }
}

@Composable
fun SingleTavlaDie(
    value: Int,
    size: Dp = 36.dp,
    isUsed: Boolean = false
) {
    Surface(
        modifier = Modifier
            .size(size)
            .alpha(if (isUsed) 0.35f else 1f),
        shape = RoundedCornerShape(9.dp),
        color = Color.White,
        shadowElevation = if (isUsed) 1.dp else 5.dp
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(Color.White, Color(0xFFE2E8F0))))
                .padding(5.dp)
        ) {
            val w = this.size.width
            val h = this.size.height
            val r = w * 0.105f
            val pipColor = if (value == 1 || value == 4) PointRed else Color(0xFF0F172A)

            val tl = Offset(w * 0.22f, h * 0.22f)
            val tr = Offset(w * 0.78f, h * 0.22f)
            val ml = Offset(w * 0.22f, h * 0.50f)
            val mc = Offset(w * 0.50f, h * 0.50f)
            val mr = Offset(w * 0.78f, h * 0.50f)
            val bl = Offset(w * 0.22f, h * 0.78f)
            val br = Offset(w * 0.78f, h * 0.78f)

            val pips = when (value) {
                1 -> listOf(mc)
                2 -> listOf(tl, br)
                3 -> listOf(tl, mc, br)
                4 -> listOf(tl, tr, bl, br)
                5 -> listOf(tl, tr, mc, bl, br)
                6 -> listOf(tl, tr, ml, mr, bl, br)
                else -> emptyList()
            }
            pips.forEach { center ->
                drawCircle(color = pipColor, radius = r, center = center)
            }
        }
    }
}

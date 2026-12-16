package com.dirtyseven.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airplanemodegames.ads.RewardStore
import com.airplanemodegames.i18n.tr
import com.dirtyseven.game.model.Card
import com.dirtyseven.game.model.Rank

private val CrimsonInk = Color(0xFFE11D48)
private val SlateInk = Color(0xFF0F172A)
private val PlayableGlow = Color(0xFF38BDF8)

@Composable
fun PlayingCardFace(
    card: Card,
    modifier: Modifier = Modifier,
    width: Dp = 74.dp,
    height: Dp = 108.dp,
    isPlayableHighlight: Boolean = false,
    isDimmed: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val liftOffset by animateDpAsState(
        targetValue = if (isPlayableHighlight) (-12).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cardLift"
    )
    val inkColor = if (card.suit.isRed) CrimsonInk else SlateInk
    val shape = RoundedCornerShape(13.dp)

    val specialTag = when (card.rank) {
        Rank.SEVEN -> "+3"
        Rank.JACK -> tr("WILD", "JOKER", "WAHL", "JOKER", "COLOR", "万能")
        Rank.TEN -> tr("REV", "TERS", "DREH", "SENS", "GIRO", "反转")
        Rank.ACE -> tr("SKIP", "ATLA", "STOPP", "PASSE", "SALTA", "跳过")
        else -> null
    }

    Surface(
        modifier = modifier
            .offset(y = liftOffset)
            .width(width)
            .height(height)
            .alpha(if (isDimmed) 0.55f else 1f)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color.Transparent,
        shadowElevation = if (isPlayableHighlight) 12.dp else 5.dp,
        border = BorderStroke(
            width = if (isPlayableHighlight) 2.dp else 1.dp,
            color = if (isPlayableHighlight) PlayableGlow else Color(0xFFCBD5E1)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9))))
                .padding(6.dp)
        ) {
            // Top-left index
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.label,
                    color = inkColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 15.sp
                )
                Text(
                    text = card.suit.symbol,
                    color = inkColor,
                    fontSize = 12.sp,
                    lineHeight = 12.sp
                )
            }

            // Center emblem
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = card.suit.symbol,
                    color = inkColor,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )
                if (specialTag != null) {
                    Surface(
                        shape = CircleShape,
                        color = inkColor.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = specialTag,
                            color = inkColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Bottom-right inverted index
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .rotate(180f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.label,
                    color = inkColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 14.sp
                )
                Text(
                    text = card.suit.symbol,
                    color = inkColor,
                    fontSize = 11.sp,
                    lineHeight = 11.sp
                )
            }
        }
    }
}

@Composable
fun PlayingCardBack(
    modifier: Modifier = Modifier,
    width: Dp = 74.dp,
    height: Dp = 108.dp,
    badgeText: String? = null,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val skin by RewardStore.selectedTableSkin.collectAsState()
    val skinStart = Color(skin.gradientStartArgb)
    val skinEnd = Color(skin.gradientEndArgb)
    val skinTrim = Color(skin.trimArgb)
    val shape = RoundedCornerShape(13.dp)
    Surface(
        modifier = modifier
            .width(width)
            .height(height)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color.Transparent,
        shadowElevation = if (highlightBorder) 10.dp else 5.dp,
        border = BorderStroke(
            width = if (highlightBorder) 2.dp else 1.5.dp,
            color = if (highlightBorder) PlayableGlow else skinTrim.copy(alpha = 0.78f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(skinStart, skinEnd))),
            contentAlignment = Alignment.Center
        ) {
            // Crisp geometric diamond back ornament
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                drawRoundRect(
                    color = skinTrim.copy(alpha = 0.30f),
                    topLeft = Offset.Zero,
                    size = Size(this.size.width, this.size.height),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val diamond = Path().apply {
                    moveTo(cx, cy - 16.dp.toPx())
                    lineTo(cx + 11.dp.toPx(), cy)
                    lineTo(cx, cy + 16.dp.toPx())
                    lineTo(cx - 11.dp.toPx(), cy)
                    close()
                }
                drawPath(diamond, color = skinTrim.copy(alpha = 0.18f))
            }

            if (badgeText != null) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MiniOpponentCardStack(cardCount: Int) {
    val skin by RewardStore.selectedTableSkin.collectAsState()
    val visibleBacks = cardCount.coerceIn(1, 4)
    Row(horizontalArrangement = Arrangement.spacedBy((-7).dp)) {
        repeat(visibleBacks) {
            Surface(
                modifier = Modifier.size(width = 14.dp, height = 20.dp),
                shape = RoundedCornerShape(4.dp),
                color = Color(skin.gradientStartArgb),
                border = BorderStroke(0.8.dp, Color(skin.trimArgb).copy(alpha = 0.75f))
            ) {}
        }
    }
}

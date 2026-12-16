package com.okey.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airplanemodegames.ads.RewardStore
import com.airplanemodegames.ads.TableSkin
import com.airplanemodegames.i18n.tr
import com.okey.game.model.OkeyTile
import com.okey.game.model.OpponentSummary
import com.okey.game.model.RACK_COLUMNS
import com.okey.game.model.SeatType
import com.okey.game.model.TileColor

fun tileInkColor(color: TileColor?): Color = when (color) {
    TileColor.RED -> Color(0xFFE11D48)
    TileColor.BLACK -> Color(0xFF1E293B)
    TileColor.BLUE -> Color(0xFF0284C7)
    TileColor.YELLOW -> Color(0xFFD97706)
    null -> Color(0xFFE11D48)
}

@Composable
fun OkeyTileView(
    tile: OkeyTile,
    okeyColor: TileColor,
    okeyNumber: Int,
    modifier: Modifier = Modifier,
    width: Dp = 25.dp,
    height: Dp = 38.dp,
    isSelected: Boolean = false,
    isWinningDiscard: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val isRealOkey = tile.isRealOkey(okeyColor, okeyNumber)
    val lift by animateDpAsState(
        targetValue = if (isSelected) (-6).dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tileLift"
    )
    val shape = RoundedCornerShape(7.dp)
    val borderColor = when {
        isSelected -> Color(0xFF34D399)
        isWinningDiscard -> Color(0xFFFBBF24)
        isRealOkey -> Color(0xFFFBBF24).copy(alpha = 0.85f)
        else -> Color(0xFFD6CBB5)
    }
    val borderWidth = if (isSelected || isWinningDiscard) 2.dp else 1.dp

    Surface(
        modifier = modifier
            .size(width = width, height = height)
            .offset(y = lift)
            .shadow(if (isSelected) 8.dp else 3.dp, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFFF3ECDC))
                    )
                )
                .padding(vertical = 2.dp, horizontal = 1.dp)
        ) {
            if (tile.isFakeJoker) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "★",
                        color = tileInkColor(okeyColor),
                        fontSize = (width.value * 0.50f).sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 14.sp
                    )
                }
            } else {
                val ink = tileInkColor(tile.color)
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = tile.number.toString(),
                        color = ink,
                        fontSize = (width.value * 0.50f).coerceIn(10f, 17f).sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 15.sp
                    )
                    // Recessed colored dimple
                    Canvas(modifier = Modifier.size(5.dp)) {
                        drawCircle(color = Color.Black.copy(alpha = 0.14f), radius = size.minDimension / 2f)
                        drawCircle(
                            color = if (isRealOkey) Color(0xFFF59E0B) else ink.copy(alpha = 0.8f),
                            radius = size.minDimension * 0.38f
                        )
                    }
                }
            }

            if (isRealOkey) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 1.dp, end = 2.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF59E0B))
                )
            }
        }
    }
}

@Composable
fun OkeyTileBackView(
    count: Int,
    canDraw: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin by RewardStore.selectedTableSkin.collectAsState()
    val isCustomSkin = skin != TableSkin.ROYAL_COBALT
    val shape = RoundedCornerShape(10.dp)
    Surface(
        modifier = modifier
            .size(width = 50.dp, height = 66.dp)
            .shadow(if (canDraw) 8.dp else 4.dp, shape)
            .clickable(enabled = canDraw) { onClick() },
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            if (canDraw) 2.dp else 1.dp,
            if (canDraw) Color(0xFF34D399) else if (isCustomSkin) Color(skin.trimArgb).copy(alpha = 0.7f) else Color(0xFFD6CBB5)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isCustomSkin) {
                        Brush.verticalGradient(listOf(Color(skin.gradientStartArgb), Color(skin.gradientEndArgb)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFFFFFDF8), Color(0xFFE6DCC4)))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$count",
                    color = if (isCustomSkin) Color(0xFFF8FAFC) else Color(0xFF1E293B),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = if (canDraw) {
                        tr("DRAW", "ÇEK", "ZIEHEN", "PIOCHE", "ROBAR", "摸牌")
                    } else {
                        tr("DECK", "DESTE", "STAPEL", "TAS", "MAZO", "牌堆")
                    },
                    color = if (canDraw) {
                        if (isCustomSkin) Color(0xFF6EE7B7) else Color(0xFF059669)
                    } else {
                        if (isCustomSkin) Color(skin.trimArgb).copy(alpha = 0.85f) else Color(0xFF64748B)
                    },
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun OkeyRackView(
    rack: List<OkeyTile?>,
    okeyColor: TileColor,
    okeyNumber: Int,
    selectedSlot: Int?,
    winningDiscardIds: Set<Int>,
    onSlotTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color(0xFF92400E).copy(alpha = 0.65f)),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF5C341E), Color(0xFF3E2112), Color(0xFF2B160B))
                    )
                )
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (row in 0 until 2) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Continuous sculpted shelf groove at bottom of each row
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.42f),
                            start = Offset(4f, size.height - 3f),
                            end = Offset(size.width - 4f, size.height - 3f),
                            strokeWidth = 5f
                        )
                        drawLine(
                            color = Color(0xFFD97706).copy(alpha = 0.18f),
                            start = Offset(4f, size.height - 1f),
                            end = Offset(size.width - 4f, size.height - 1f),
                            strokeWidth = 1.5f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (col in 0 until RACK_COLUMNS) {
                            val slotIdx = row * RACK_COLUMNS + col
                            val tile = rack.getOrNull(slotIdx)
                            val isSelected = selectedSlot == slotIdx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onSlotTap(slotIdx) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (tile != null) {
                                    OkeyTileView(
                                        tile = tile,
                                        okeyColor = okeyColor,
                                        okeyNumber = okeyNumber,
                                        width = 22.dp,
                                        height = 36.dp,
                                        isSelected = isSelected,
                                        isWinningDiscard = winningDiscardIds.contains(tile.id)
                                    )
                                } else if (selectedSlot != null) {
                                    // Subtle minimal dot showing empty drop slot only while moving a tile
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFBBF24).copy(alpha = 0.35f))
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

@Composable
fun OpponentSeatCard(
    opponent: OpponentSummary,
    okeyColor: TileColor,
    okeyNumber: Int,
    canTakeTopDiscard: Boolean,
    onTakeDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lastDiscard = opponent.discardPile.lastOrNull()
    val active = opponent.isCurrentTurn

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (active) Color(0xFF133A2C) else Color(0xFF0A2018).copy(alpha = 0.86f),
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.10f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) Color(0xFFFBBF24).copy(alpha = 0.2f)
                            else Color.White.copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (opponent.type == SeatType.BOT) Icons.Rounded.SmartToy else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (active) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                        modifier = Modifier.size(14.dp)
                    )
                }

                Column {
                    Text(
                        text = opponent.name,
                        color = if (active) Color(0xFFFBBF24) else Color(0xFFF8FAFC),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr(
                            "${opponent.score} pts",
                            "${opponent.score} puan",
                            "${opponent.score} Pkt.",
                            "${opponent.score} pts",
                            "${opponent.score} pts",
                            "${opponent.score} 分"
                        ),
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp
                    )
                }
            }

            if (lastDiscard != null) {
                OkeyTileView(
                    tile = lastDiscard,
                    okeyColor = okeyColor,
                    okeyNumber = okeyNumber,
                    width = 25.dp,
                    height = 36.dp,
                    isSelected = canTakeTopDiscard,
                    isWinningDiscard = canTakeTopDiscard,
                    onClick = if (canTakeTopDiscard) onTakeDiscard else null
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 25.dp, height = 36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                )
            }
        }
    }
}

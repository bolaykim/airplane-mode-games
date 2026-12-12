package com.dirtyseven.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.dirtyseven.game.model.Card
import com.dirtyseven.game.model.PlayDirection
import com.dirtyseven.game.model.PlayerGameView
import com.dirtyseven.game.model.PublicPlayerInfo
import com.dirtyseven.game.model.Rank
import com.dirtyseven.game.model.Suit
import com.dirtyseven.game.ui.SessionRole
import com.dirtyseven.game.ui.components.MiniOpponentCardStack
import com.dirtyseven.game.ui.components.PlayingCardBack
import com.dirtyseven.game.ui.components.PlayingCardFace

private val TableCenter = Color(0xFF13254C)
private val TableEdge = Color(0xFF070E20)
private val GlassSurface = Color(0xFF162447)
private val GlassBorder = Color(0xFF283E70)
private val SkyPrimary = Color(0xFF38BDF8)
private val CrimsonSuit = Color(0xFFE11D48)
private val ObsidianSuit = Color(0xFF0F172A)
private val AmberFire = Color(0xFFF97316)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun GameTableScreen(
    view: PlayerGameView,
    role: SessionRole,
    pendingJackCard: Card?,
    onCardTap: (Card) -> Unit,
    onDrawOrPenalty: () -> Unit,
    onPassTurn: () -> Unit,
    onToggleTek: () -> Unit,
    onPickSuitForJack: (Suit) -> Unit,
    onCancelJackDialog: () -> Unit,
    onPlayAgain: () -> Unit,
    onShowRules: () -> Unit,
    onLeaveTable: () -> Unit
) {
    val mySeat = view.mySeatIndex
    val leftSeat = view.players[(mySeat + 1) % 4]
    val topSeat = view.players[(mySeat + 2) % 4]
    val rightSeat = view.players[(mySeat + 3) % 4]
    val meInfo = view.players[mySeat]

    val isMyTurn = view.winnerSeatIndex == null && view.currentTurnSeat == mySeat

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(TableCenter, TableEdge)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Subtle center casino ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = SkyPrimary.copy(alpha = 0.08f),
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Minimal Top Bar + Across Opponent
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onLeaveTable,
                        shape = CircleShape,
                        color = GlassSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                tr("Exit", "Çıkış", "Beenden", "Quitter", "Salir", "退出"),
                                tint = TextWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = GlassSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Autorenew,
                                contentDescription = null,
                                tint = SkyPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (view.direction == PlayDirection.CLOCKWISE) {
                                    tr("Clockwise", "Saat Yönü", "Im Uhrzeigersinn", "Sens horaire", "Sentido horario", "顺时针")
                                } else {
                                    tr("Reversed", "Ters Yön", "Umgekehrt", "Sens inversé", "Invertido", "逆时针")
                                },
                                color = TextWhite,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        onClick = onShowRules,
                        shape = CircleShape,
                        color = GlassSurface.copy(alpha = 0.85f),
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

                Spacer(modifier = Modifier.height(8.dp))
                OpponentSeatBadge(player = topSeat, modifier = Modifier.width(172.dp))
            }

            // 2. Center Table: Left Seat + Center Piles + Right Seat
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OpponentSeatBadge(
                        player = leftSeat,
                        compactVertical = true,
                        modifier = Modifier.width(84.dp)
                    )

                    CenterTableArea(
                        view = view,
                        isMyTurn = isMyTurn,
                        onDrawOrPenalty = onDrawOrPenalty
                    )

                    OpponentSeatBadge(
                        player = rightSeat,
                        compactVertical = true,
                        modifier = Modifier.width(84.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Minimal Turn Pill (replaces clunky full-width text banner)
                Surface(
                    shape = CircleShape,
                    color = when {
                        view.pendingDrawCount > 0 -> CrimsonSuit.copy(alpha = 0.22f)
                        isMyTurn -> SkyPrimary.copy(alpha = 0.16f)
                        else -> Color.Black.copy(alpha = 0.28f)
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            view.pendingDrawCount > 0 -> CrimsonSuit
                            isMyTurn -> SkyPrimary.copy(alpha = 0.55f)
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                    )
                ) {
                    val activeName = view.players.getOrNull(view.currentTurnSeat)?.name
                        ?: tr("Opponent", "Rakip", "Gegner", "Adversaire", "Rival", "对手")
                    Text(
                        text = when {
                            view.pendingDrawCount > 0 && isMyTurn -> tr(
                                "Stack a 7 or draw +${view.pendingDrawCount}",
                                "7 atarak katla veya +${view.pendingDrawCount} çek",
                                "7 stapeln oder +${view.pendingDrawCount} ziehen",
                                "Empilez un 7 ou piochez +${view.pendingDrawCount}",
                                "Apila un 7 o roba +${view.pendingDrawCount}",
                                "打出 7 叠加或罚摸 +${view.pendingDrawCount}"
                            )
                            isMyTurn && view.hasDrawnThisTurn -> tr(
                                "Play drawn card or Pass",
                                "Çekilen kartı oyna veya Pas geç",
                                "Gezogene Karte spielen oder Passen",
                                "Jouez la carte piochée ou Passez",
                                "Juega la carta robada o Pasa",
                                "打出刚摸的牌或过牌"
                            )
                            isMyTurn -> tr(
                                "Your turn • Play a card or Draw",
                                "Sıra sende • Kart oyna veya Çek",
                                "Dein Zug • Karte spielen oder Ziehen",
                                "Votre tour • Jouez ou Piochez",
                                "Tu turno • Juega una carta o Roba",
                                "轮到你 • 出牌或摸牌"
                            )
                            else -> tr(
                                "$activeName's turn…",
                                "$activeName oynuyor…",
                                "$activeName ist am Zug…",
                                "Tour de $activeName…",
                                "Turno de $activeName…",
                                "轮到 $activeName…"
                            )
                        },
                        color = when {
                            view.pendingDrawCount > 0 -> Color(0xFFFFB4C4)
                            isMyTurn -> SkyPrimary
                            else -> TextMuted
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            // 3. Frameless Floating Hand + Action Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isMyTurn) SkyPrimary else GlassSurface,
                            border = BorderStroke(1.dp, if (isMyTurn) SkyPrimary else GlassBorder)
                        ) {
                            Text(
                                text = meInfo.name + if (isMyTurn) {
                                    tr(" • Turn", " • Sıra Sende", " • Am Zug", " • Tour", " • Turno", " • 出牌")
                                } else {
                                    ""
                                },
                                color = if (isMyTurn) TableEdge else TextWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        if (meInfo.declaredTek) {
                            TekFlameBadge()
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (view.myHand.size == 2 && view.winnerSeatIndex == null) {
                            Button(
                                onClick = onToggleTek,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (view.myTekArmed) AmberFire else GlassSurface,
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.dp, AmberFire),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (view.myTekArmed) {
                                        tr("TEK Armed", "TEK Hazır", "TEK Aktiv", "TEK Prêt", "TEK Listo", "已报单")
                                    } else {
                                        tr("Call TEK", "TEK De", "TEK Rufen", "Dire TEK", "Cantar TEK", "报单 TEK")
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isMyTurn && view.hasDrawnThisTurn) {
                            Button(
                                onClick = onPassTurn,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GlassSurface,
                                    contentColor = TextWhite
                                ),
                                border = BorderStroke(1.dp, GlassBorder),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(
                                    tr("Pass", "Pas", "Passen", "Passer", "Pasar", "过牌"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Frameless floating hand (no boxy container!)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy((-16).dp, Alignment.CenterHorizontally)
                ) {
                    items(items = view.myHand, key = { it.id }) { card ->
                        val playable = isCardLegalOnClient(view, isMyTurn, card)
                        PlayingCardFace(
                            card = card,
                            width = 74.dp,
                            height = 108.dp,
                            isPlayableHighlight = playable,
                            isDimmed = isMyTurn && !playable,
                            onClick = { onCardTap(card) }
                        )
                    }
                }
            }
        }

        if (pendingJackCard != null) {
            SuitSelectionDialog(
                myHand = view.myHand,
                playedJack = pendingJackCard,
                onSelectSuit = onPickSuitForJack,
                onDismiss = onCancelJackDialog
            )
        }

        if (view.winnerSeatIndex != null) {
            MatchFinishedDialog(
                view = view,
                canHostRematch = (role == SessionRole.SOLO_HOST || role == SessionRole.BLUETOOTH_HOST),
                onPlayAgain = onPlayAgain,
                onLeaveTable = onLeaveTable
            )
        }
    }
}

private fun isCardLegalOnClient(view: PlayerGameView, isMyTurn: Boolean, card: Card): Boolean {
    if (!isMyTurn) return false
    if (view.hasDrawnThisTurn && view.lastDrawnCardId != null && card.id != view.lastDrawnCardId) {
        return false
    }
    if (view.pendingDrawCount > 0) {
        return card.rank == Rank.SEVEN
    }
    if (card.rank == Rank.JACK) return true
    return card.suit == view.activeSuit || card.rank == view.topDiscard.rank
}

@Composable
private fun CenterTableArea(
    view: PlayerGameView,
    isMyTurn: Boolean,
    onDrawOrPenalty: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val suitColor = if (view.activeSuit.isRed) CrimsonSuit else ObsidianSuit
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = view.activeSuit.symbol,
                        color = suitColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = view.activeSuit.uiName(),
                        color = ObsidianSuit,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (view.pendingDrawCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = CrimsonSuit,
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "+${view.pendingDrawCount}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val canTapDeck = isMyTurn && !view.hasDrawnThisTurn
            PlayingCardBack(
                width = 68.dp,
                height = 100.dp,
                badgeText = "${view.drawPileCount}",
                highlightBorder = canTapDeck,
                onClick = if (canTapDeck) onDrawOrPenalty else null
            )

            PlayingCardFace(
                card = view.topDiscard,
                width = 68.dp,
                height = 100.dp
            )
        }
    }
}

@Composable
private fun OpponentSeatBadge(
    player: PublicPlayerInfo,
    modifier: Modifier = Modifier,
    compactVertical: Boolean = false
) {
    val active = player.isCurrentTurn
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (active) Color(0xFF1D3566) else GlassSurface.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) SkyPrimary else GlassBorder
        )
    ) {
        if (compactVertical) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (active) SkyPrimary.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (player.isBot) Icons.Rounded.SmartToy else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (active) SkyPrimary else TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = player.name,
                    color = if (active) SkyPrimary else TextWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                MiniOpponentCardStack(cardCount = player.cardCount)
                if (player.declaredTek) {
                    TekFlameBadge()
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (active) SkyPrimary.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (player.isBot) Icons.Rounded.SmartToy else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (active) SkyPrimary else TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column {
                        Text(
                            text = player.name,
                            color = if (active) SkyPrimary else TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr(
                                "${player.cardCount} cards",
                                "${player.cardCount} kart",
                                "${player.cardCount} Karten",
                                "${player.cardCount} cartes",
                                "${player.cardCount} cartas",
                                "${player.cardCount} 张牌"
                            ),
                            color = TextMuted,
                            fontSize = 10.5.sp
                        )
                    }
                }
                if (player.declaredTek) {
                    TekFlameBadge()
                } else {
                    MiniOpponentCardStack(cardCount = player.cardCount)
                }
            }
        }
    }
}

@Composable
private fun TekFlameBadge() {
    Surface(shape = CircleShape, color = AmberFire) {
        Text(
            text = "TEK",
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SuitSelectionDialog(
    myHand: List<Card>,
    playedJack: Card,
    onSelectSuit: (Suit) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, SkyPrimary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = tr("Choose Suit", "Renk Seç", "Farbe wählen", "Choisir la couleur", "Elegir palo", "选择花色"),
                    color = TextWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                val remaining = myHand.filter { it.id != playedJack.id }
                val rows = Suit.entries.chunked(2)
                for (pair in rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (suit in pair) {
                            val countInHand = remaining.count { it.suit == suit }
                            val suitColor = if (suit.isRed) CrimsonSuit else ObsidianSuit
                            Surface(
                                onClick = { onSelectSuit(suit) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                shadowElevation = 4.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = suit.symbol,
                                        color = suitColor,
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = suit.uiName(),
                                        color = ObsidianSuit,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tr(
                                            "$countInHand in hand",
                                            "Elde $countInHand",
                                            "$countInHand auf der Hand",
                                            "$countInHand en main",
                                            "$countInHand en mano",
                                            "手牌 $countInHand 张"
                                        ),
                                        color = Color(0xFF64748B),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr("Cancel", "İptal", "Abbrechen", "Annuler", "Cancelar", "取消"), color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun MatchFinishedDialog(
    view: PlayerGameView,
    canHostRematch: Boolean,
    onPlayAgain: () -> Unit,
    onLeaveTable: () -> Unit
) {
    val winner = view.players.getOrNull(view.winnerSeatIndex ?: 0)
    val didIWin = view.winnerSeatIndex == view.mySeatIndex

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, SkyPrimary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val winnerName = winner?.name ?: tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
                Text(
                    text = if (didIWin) {
                        tr("Victory!", "Zafer!", "Sieg!", "Victoire !", "¡Victoria!", "胜利！")
                    } else {
                        tr("Match Complete", "Maç Bitti", "Spiel beendet", "Partie terminée", "Partida terminada", "对局结束")
                    },
                    color = SkyPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = tr(
                        "$winnerName finished first",
                        "$winnerName ilk olarak bitirdi",
                        "$winnerName wurde Erster",
                        "$winnerName a terminé en premier",
                        "$winnerName terminó primero",
                        "$winnerName 率先出完手牌"
                    ),
                    color = TextWhite,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    view.standings.forEach { st ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${st.rankPosition}. ${st.name}",
                                color = if (st.remainingCards == 0) SkyPrimary else TextWhite,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (st.remainingCards == 0) {
                                    tr("Winner", "Kazanan", "Sieger", "Gagnant", "Ganador", "获胜")
                                } else {
                                    tr(
                                        "${st.remainingCards} cards",
                                        "${st.remainingCards} kart",
                                        "${st.remainingCards} Karten",
                                        "${st.remainingCards} cartes",
                                        "${st.remainingCards} cartas",
                                        "${st.remainingCards} 张牌"
                                    )
                                },
                                color = if (st.remainingCards == 0) SkyPrimary else TextMuted,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (canHostRematch) {
                    Button(
                        onClick = onPlayAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary, contentColor = TableEdge),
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
                        tr("Waiting for host…", "Masa sahibi bekleniyor…", "Warte auf Host…", "En attente de l'hôte…", "Esperando al anfitrión…", "等待房主…"),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = onLeaveTable,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("Leave Table", "Masadan Ayrıl", "Tisch verlassen", "Quitter la table", "Salir de la mesa", "离开牌桌"),
                        color = TextMuted
                    )
                }
            }
        }
    }
}

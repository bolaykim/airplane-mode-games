package com.okey.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Filter2
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.okey.game.engine.OkeyHandValidator
import com.okey.game.model.PlayerGameView
import com.okey.game.model.RoundEndReason
import com.okey.game.model.RoundSummary
import com.okey.game.model.TurnPhase
import com.okey.game.ui.SessionRole
import com.okey.game.ui.SessionUiState
import com.okey.game.ui.components.OkeyRackView
import com.okey.game.ui.components.OkeyTileBackView
import com.okey.game.ui.components.OkeyTileView
import com.okey.game.ui.components.OpponentSeatCard
import com.okey.game.ui.components.tileInkColor

private val FeltCenter = Color(0xFF134E3A)
private val FeltEdge = Color(0xFF072118)
private val BgDeep = Color(0xFF05130E)
private val GlassSurface = Color(0xFF0C261D)
private val GoldPrimary = Color(0xFFFBBF24)
private val EmeraldBright = Color(0xFF34D399)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun GameBoardScreen(
    state: SessionUiState,
    view: PlayerGameView,
    onRackSlotTap: (Int) -> Unit,
    onDrawFromPile: () -> Unit,
    onDrawFromLeftDiscard: () -> Unit,
    onDiscardSelected: () -> Unit,
    onFinishRound: () -> Unit,
    onClaimGosterge: () -> Unit,
    onAutoArrange: (Boolean) -> Unit,
    onRevealPassAndPlay: () -> Unit,
    onNextRoundOrMatch: () -> Unit,
    onReturnToLobby: () -> Unit,
    onOpenRules: () -> Unit
) {
    val isMyTurn = view.currentTurnSeat == view.viewerSeat
    val canDraw = isMyTurn && view.phase == TurnPhase.WAITING_DRAW
    val canDiscard = isMyTurn && view.phase == TurnPhase.WAITING_DISCARD
    val selectedTile = state.selectedSlot?.let { view.myRack.getOrNull(it) }

    val winningDiscards = remember(view.myRack, canDiscard, view.okeyColor, view.okeyNumber) {
        if (!canDiscard) emptyList()
        else {
            val tiles = view.myRack.filterNotNull()
            if (tiles.size == 15) {
                OkeyHandValidator.findWinningDiscards(tiles, view.okeyColor, view.okeyNumber)
            } else emptyList()
        }
    }
    val winningIds = remember(winningDiscards) { winningDiscards.map { it.first.id }.toSet() }

    val rightOpp = view.opponents.getOrNull(0)
    val acrossOpp = view.opponents.getOrNull(1)
    val leftOpp = view.opponents.getOrNull(2)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(FeltCenter, FeltEdge, BgDeep)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Minimal Floating HUD Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onReturnToLobby,
                    shape = CircleShape,
                    color = GlassSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Exit", "Çıkış", "Beenden", "Quitter", "Salir", "退出"),
                            tint = TextWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Round + Active Okey Pill
                Surface(
                    shape = CircleShape,
                    color = GlassSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr(
                                "R${view.roundNumber}",
                                "El ${view.roundNumber}",
                                "R${view.roundNumber}",
                                "M${view.roundNumber}",
                                "R${view.roundNumber}",
                                "第${view.roundNumber}局"
                            ),
                            color = TextMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(TextMuted.copy(alpha = 0.5f))
                        )
                        Text(
                            text = tr(
                                "Joker ${view.okeyNumber}",
                                "Okey ${view.okeyNumber}",
                                "Joker ${view.okeyNumber}",
                                "Joker ${view.okeyNumber}",
                                "Comodín ${view.okeyNumber}",
                                "百搭 ${view.okeyNumber}"
                            ),
                            color = tileInkColor(view.okeyColor).let {
                                if (it == Color(0xFF1E293B)) TextWhite else it
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Surface(
                    onClick = onOpenRules,
                    shape = CircleShape,
                    color = GlassSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = tr("Rules", "Kurallar", "Regeln", "Règles", "Reglas", "规则"),
                            tint = TextWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 2. Open Velvet Felt Table Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (acrossOpp != null) {
                    OpponentSeatCard(
                        opponent = acrossOpp,
                        okeyColor = view.okeyColor,
                        okeyNumber = view.okeyNumber,
                        canTakeTopDiscard = false,
                        onTakeDiscard = {},
                        modifier = Modifier.width(176.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leftOpp != null) {
                        OpponentSeatCard(
                            opponent = leftOpp,
                            okeyColor = view.okeyColor,
                            okeyNumber = view.okeyNumber,
                            canTakeTopDiscard = canDraw && leftOpp.discardPile.isNotEmpty(),
                            onTakeDiscard = onDrawFromLeftDiscard,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Center Indicator + Deck
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OkeyTileView(
                            tile = view.indicatorTile,
                            okeyColor = view.okeyColor,
                            okeyNumber = view.okeyNumber,
                            width = 36.dp,
                            height = 52.dp
                        )

                        OkeyTileBackView(
                            count = view.drawPileCount,
                            canDraw = canDraw,
                            onClick = onDrawFromPile
                        )
                    }

                    if (rightOpp != null) {
                        OpponentSeatCard(
                            opponent = rightOpp,
                            okeyColor = view.okeyColor,
                            okeyNumber = view.okeyNumber,
                            canTakeTopDiscard = false,
                            onTakeDiscard = {},
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Minimal floating turn pill instead of heavy boxed banner
                val selectedTileDesc = if (selectedTile != null) {
                    if (selectedTile.isFakeJoker) {
                        tr("False Joker", "Sahte Okey", "Falscher Joker", "Faux Joker", "Comodín falso", "假百搭")
                    } else {
                        "${selectedTile.number}"
                    }
                } else ""
                val activeOppName = view.opponents.firstOrNull { it.isCurrentTurn }?.name
                    ?: tr("opponent", "rakip", "Gegner", "l'adversaire", "el rival", "对手")

                Surface(
                    shape = CircleShape,
                    color = if (isMyTurn) GoldPrimary.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(
                        1.dp,
                        if (isMyTurn) GoldPrimary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f)
                    )
                ) {
                    Text(
                        text = when {
                            canDraw -> tr(
                                "Your turn • Draw from deck or left tile",
                                "Sıra sende • Ortadan veya soldan taş çek",
                                "Dein Zug • Vom Stapel oder links ziehen",
                                "À vous • Piochez au centre ou à gauche",
                                "Tu turno • Roba del mazo o de la izquierda",
                                "轮到你 • 从牌堆或左侧弃牌摸牌"
                            )
                            canDiscard && winningDiscards.isNotEmpty() -> tr(
                                "Winning hand ready! Tap Finish",
                                "El bitmeye hazır! Bitir'e dokun",
                                "Gewinnhand bereit! Tippe auf Beenden",
                                "Main gagnante prête ! Appuyez sur Finir",
                                "¡Mano ganadora lista! Pulsa Cerrar",
                                "已可胡牌！点击胡牌"
                            )
                            canDiscard && selectedTile != null -> tr(
                                "Tap Discard to throw $selectedTileDesc",
                                "$selectedTileDesc atmak için Taş At'a dokun",
                                "Tippe auf Ablegen, um $selectedTileDesc abzuwerfen",
                                "Appuyez sur Jeter pour défausser $selectedTileDesc",
                                "Pulsa Descartar para tirar $selectedTileDesc",
                                "点击出牌打出 $selectedTileDesc"
                            )
                            canDiscard -> tr(
                                "Select a tile to discard",
                                "Atmak için bir taş seç",
                                "Wähle einen Stein zum Ablegen",
                                "Sélectionnez une tuile à défausser",
                                "Selecciona una ficha para descartar",
                                "请选择一张要打出的牌"
                            )
                            else -> tr(
                                "Waiting for $activeOppName…",
                                "$activeOppName bekleniyor…",
                                "Warten auf $activeOppName…",
                                "En attente de $activeOppName…",
                                "Esperando a $activeOppName…",
                                "等待 $activeOppName…"
                            )
                        },
                        color = if (isMyTurn) GoldPrimary else TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            // 3. Clean Action Toolbar + Right-Hand Discard Slot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Player Score Pill + Direct Discard Drop Zone
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val myDisplayName = state.lobbySeats.getOrNull(view.viewerSeat)?.name
                        ?: tr("You", "Sen", "Du", "Vous", "Tú", "你")
                    val myScoreLabel = tr(
                        "${view.myScore} pts",
                        "${view.myScore} puan",
                        "${view.myScore} Pkt.",
                        "${view.myScore} pts",
                        "${view.myScore} pts",
                        "${view.myScore} 分"
                    )
                    Surface(
                        shape = CircleShape,
                        color = GlassSurface,
                        border = BorderStroke(1.dp, if (isMyTurn) GoldPrimary else Color.White.copy(alpha = 0.12f))
                    ) {
                        Text(
                            text = "$myDisplayName • $myScoreLabel",
                            color = if (isMyTurn) GoldPrimary else TextWhite,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    val myTopDiscard = view.myDiscardPile.lastOrNull()
                    val canDropHere = canDiscard && selectedTile != null
                    Box(
                        modifier = Modifier
                            .size(width = 26.dp, height = 36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (canDropHere) EmeraldBright.copy(alpha = 0.2f)
                                else Color.Black.copy(alpha = 0.25f)
                            )
                            .border(
                                1.dp,
                                if (canDropHere) EmeraldBright else Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(6.dp)
                            )
                            .clickable(enabled = canDropHere) { onDiscardSelected() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (myTopDiscard != null && !canDropHere) {
                            OkeyTileView(
                                tile = myTopDiscard,
                                okeyColor = view.okeyColor,
                                okeyNumber = view.okeyNumber,
                                width = 22.dp,
                                height = 32.dp
                            )
                        } else if (canDropHere) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = tr("Drop Discard", "Taşı At", "Stein ablegen", "Défausser", "Soltar descarte", "打出弃牌"),
                                tint = EmeraldBright,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Compact Pill Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onAutoArrange(false) },
                        shape = CircleShape,
                        color = GlassSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.LinearScale, null, tint = TextMuted, modifier = Modifier.size(14.dp))
                            Text(
                                text = tr("Runs", "Seri", "Reihen", "Suites", "Escaleras", "顺子"),
                                color = TextWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = { onAutoArrange(true) },
                        shape = CircleShape,
                        color = GlassSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Filter2, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                            Text(
                                text = tr("Pairs", "Çift", "Paare", "Paires", "Parejas", "对子"),
                                color = TextWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (view.canClaimGosterge) {
                        Button(
                            onClick = onClaimGosterge,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = BgDeep),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = tr("-1p", "-1p", "-1P", "-1p", "-1p", "-1分"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (canDiscard && winningDiscards.isNotEmpty()) {
                        Button(
                            onClick = onFinishRound,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = BgDeep),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr("Finish", "Bitir", "Beenden", "Finir", "Cerrar", "胡牌"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = onDiscardSelected,
                        enabled = canDiscard && selectedTile != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = BgDeep,
                            disabledContainerColor = GlassSurface,
                            disabledContentColor = TextMuted.copy(alpha = 0.4f)
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = tr("Discard", "Taş At", "Ablegen", "Jeter", "Descartar", "出牌"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4. Sculpted Wooden Istaka Rack
            OkeyRackView(
                rack = view.myRack,
                okeyColor = view.okeyColor,
                okeyNumber = view.okeyNumber,
                selectedSlot = state.selectedSlot,
                winningDiscardIds = winningIds,
                onSlotTap = onRackSlotTap
            )
        }

        // Pass & Play Privacy Curtain
        val curtainSeat = state.passAndPlayCurtainSeat
        if (curtainSeat != null && view.phase != TurnPhase.ROUND_OVER && view.phase != TurnPhase.MATCH_OVER) {
            val seatNum = curtainSeat + 1
            val playerName = state.lobbySeats.getOrNull(curtainSeat)?.name
                ?: tr("Player $seatNum", "Oyuncu $seatNum", "Spieler $seatNum", "Joueur $seatNum", "Jugador $seatNum", "玩家 $seatNum")
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDeep.copy(alpha = 0.96f))
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = tr("Pass Device", "Cihazı Ver", "Gerät weitergeben", "Passez l'appareil", "Pasa el dispositivo", "请传递设备"),
                            color = TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = playerName,
                            color = TextWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Button(
                            onClick = onRevealPassAndPlay,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = BgDeep),
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = tr("Show My Rack", "Istakamı Göster", "Mein Brett zeigen", "Afficher mon chevalet", "Mostrar mi atril", "显示我的牌架"),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Round / Match Summary Dialog
        val summary = view.roundSummary
        if (summary != null && (view.phase == TurnPhase.ROUND_OVER || view.phase == TurnPhase.MATCH_OVER)) {
            RoundSummaryDialog(
                summary = summary,
                seatNames = state.lobbySeats.map { it.name },
                isClient = state.role == SessionRole.BLUETOOTH_CLIENT,
                onNextRound = onNextRoundOrMatch,
                onReturnToLobby = onReturnToLobby
            )
        }
    }
}

@Composable
private fun RoundSummaryDialog(
    summary: RoundSummary,
    seatNames: List<String>,
    isClient: Boolean,
    onNextRound: () -> Unit,
    onReturnToLobby: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when {
                        summary.isMatchOver -> tr(
                            "Match Complete",
                            "Maç Bitti",
                            "Spiel beendet",
                            "Partie terminée",
                            "Partida terminada",
                            "对局结束"
                        )
                        summary.endReason == RoundEndReason.DRAW_PILE_EMPTY -> tr(
                            "Round Draw",
                            "El Berabere",
                            "Unentschieden",
                            "Manche nulle",
                            "Ronda empatada",
                            "本局平局"
                        )
                        else -> tr(
                            "Round ${summary.roundNumber} Complete",
                            "El ${summary.roundNumber} Tamamlandı",
                            "Runde ${summary.roundNumber} beendet",
                            "Manche ${summary.roundNumber} terminée",
                            "Ronda ${summary.roundNumber} completada",
                            "第 ${summary.roundNumber} 局结束"
                        )
                    },
                    color = GoldPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                if (summary.isMatchOver && summary.matchWinnerName != null) {
                    val winner = summary.matchWinnerName
                    Text(
                        text = tr(
                            "$winner Wins!",
                            "$winner Kazandı!",
                            "$winner gewinnt!",
                            "$winner gagne !",
                            "¡$winner gana!",
                            "$winner 获胜！"
                        ),
                        color = EmeraldBright,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                } else if (summary.winnerName != null && summary.winType != null) {
                    Text(
                        text = "${summary.winnerName} • ${summary.winType.uiLabel()}",
                        color = TextWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    summary.scoresBySeat.forEachIndexed { idx, score ->
                        val seatNum = idx + 1
                        val name = seatNames.getOrNull(idx)
                            ?: tr("Player $seatNum", "Oyuncu $seatNum", "Spieler $seatNum", "Joueur $seatNum", "Jugador $seatNum", "玩家 $seatNum")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = name,
                                color = if (idx == summary.winnerSeat) GoldPrimary else TextWhite,
                                fontWeight = if (idx == summary.winnerSeat) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = tr(
                                    "$score pts",
                                    "$score puan",
                                    "$score Pkt.",
                                    "$score pts",
                                    "$score pts",
                                    "$score 分"
                                ),
                                color = GoldPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }

                if (!isClient) {
                    Button(
                        onClick = onNextRound,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = BgDeep),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (summary.isMatchOver) {
                                tr("New Match", "Yeni Maç", "Neues Spiel", "Nouvelle partie", "Nueva partida", "新对局")
                            } else {
                                tr("Next Round", "Sonraki El", "Nächste Runde", "Manche suivante", "Siguiente ronda", "下一局")
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Text(
                        text = tr(
                            "Waiting for host…",
                            "Masa sahibi bekleniyor…",
                            "Warten auf den Host…",
                            "En attente de l'hôte…",
                            "Esperando al anfitrión…",
                            "等待房主…"
                        ),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = onReturnToLobby,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr("Leave Table", "Masadan Ayrıl", "Tisch verlassen", "Quitter la table", "Salir de la mesa", "离开牌桌"),
                        color = TextMuted
                    )
                }
            }
        }
    }
}

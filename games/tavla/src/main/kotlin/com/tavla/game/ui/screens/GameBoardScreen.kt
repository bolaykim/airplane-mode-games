package com.tavla.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.tavla.game.model.PlayerGameView
import com.tavla.game.model.PublicPlayerInfo
import com.tavla.game.model.RoundResultSummary
import com.tavla.game.model.TurnPhase
import com.tavla.game.ui.SessionRole
import com.tavla.game.ui.components.DicePairDisplay
import com.tavla.game.ui.components.TavlaCheckerDisc
import com.tavla.game.ui.components.TavlaWoodenBoard

private val BgDeep = Color(0xFF100809)
private val BgMid = Color(0xFF1F1012)
private val GlassSurface = Color(0xFF2B1618)
private val GlassBorder = Color(0xFF472528)
private val AmberPrimary = Color(0xFFFB923C)
private val DangerRose = Color(0xFFF43F5E)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFFA8A29E)

@Composable
fun GameBoardScreen(
    view: PlayerGameView,
    role: SessionRole,
    selectedPoint: Int?,
    onLocationTap: (Int) -> Unit,
    onRollDice: () -> Unit,
    onQuickMove: () -> Unit,
    onUndoStep: () -> Unit,
    onPassBlockedTurn: () -> Unit,
    onStartNextRound: () -> Unit,
    onPlayAgainNewMatch: () -> Unit,
    onShowRules: () -> Unit,
    onLeaveBoard: () -> Unit
) {
    val flipForBlack = !view.isPassAndPlay && view.mySeatIndex == 1
    val topPlayer = if (flipForBlack) view.players[0] else view.players[1]
    val bottomPlayer = if (flipForBlack) view.players[1] else view.players[0]

    val canActNow = if (view.isPassAndPlay) {
        view.phase != TurnPhase.ROUND_OVER && view.phase != TurnPhase.MATCH_OVER
    } else {
        view.currentTurnSeat == view.mySeatIndex &&
            view.phase != TurnPhase.ROUND_OVER &&
            view.phase != TurnPhase.MATCH_OVER
    }

    val isHostController = role != SessionRole.BLUETOOTH_CLIENT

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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Minimal Top Bar + Opponent Pill Combined
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onLeaveBoard,
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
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

                PlayerCompactPill(
                    player = topPlayer,
                    targetScore = view.targetScore,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )

                Surface(
                    onClick = onShowRules,
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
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

            // 2. Full-Height Interactive Tavla Board
            TavlaWoodenBoard(
                view = view,
                selectedPoint = selectedPoint,
                flipForBlackPlayer = flipForBlack,
                onLocationTap = onLocationTap,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // 3. Sleek Unified Bottom Dock (Player Pill + Dice + Actions)
            BottomTavlaDock(
                player = bottomPlayer,
                targetScore = view.targetScore,
                view = view,
                canActNow = canActNow,
                selectedPoint = selectedPoint,
                onRollDice = onRollDice,
                onQuickMove = onQuickMove,
                onUndoStep = onUndoStep,
                onPassBlockedTurn = onPassBlockedTurn
            )
        }

        val summary = view.roundSummary
        if (summary != null && (view.phase == TurnPhase.ROUND_OVER || view.phase == TurnPhase.MATCH_OVER)) {
            RoundOrMatchFinishedDialog(
                view = view,
                summary = summary,
                isHostController = isHostController,
                onNextRound = onStartNextRound,
                onNewMatch = onPlayAgainNewMatch,
                onLeaveBoard = onLeaveBoard
            )
        }
    }
}

@Composable
private fun PlayerCompactPill(
    player: PublicPlayerInfo,
    targetScore: Int,
    modifier: Modifier = Modifier
) {
    val active = player.isCurrentTurn
    Surface(
        shape = CircleShape,
        color = GlassSurface,
        border = BorderStroke(1.dp, if (active) AmberPrimary else GlassBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                TavlaCheckerDisc(
                    color = player.color,
                    size = 20.dp,
                    highlightRing = active
                )
                Text(
                    text = player.name,
                    color = if (active) AmberPrimary else TextWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tr(
                        "${player.pipCount}p",
                        "${player.pipCount}p",
                        "${player.pipCount}P",
                        "${player.pipCount}p",
                        "${player.pipCount}p",
                        "${player.pipCount}点"
                    ),
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }

            Surface(
                shape = CircleShape,
                color = if (active) AmberPrimary else Color.Black.copy(alpha = 0.25f)
            ) {
                Text(
                    text = "${player.matchScore}/$targetScore",
                    color = if (active) BgDeep else AmberPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomTavlaDock(
    player: PublicPlayerInfo,
    targetScore: Int,
    view: PlayerGameView,
    canActNow: Boolean,
    selectedPoint: Int?,
    onRollDice: () -> Unit,
    onQuickMove: () -> Unit,
    onUndoStep: () -> Unit,
    onPassBlockedTurn: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Dice & Contextual Action Row
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, if (canActNow) AmberPrimary.copy(alpha = 0.55f) else GlassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dice = view.diceRoll
                if (dice != null && view.phase != TurnPhase.WAITING_FOR_ROLL) {
                    DicePairDisplay(diceRoll = dice)
                } else {
                    val activeName = view.players.getOrNull(view.currentTurnSeat)?.name
                        ?: tr("Player", "Oyuncu", "Spieler", "Joueur", "Jugador", "玩家")
                    Text(
                        text = if (canActNow) {
                            tr("Your turn to roll", "Zar sırası sende", "Du bist mit Würfeln dran", "À vous de lancer", "Tu turno de tirar", "轮到你掷骰")
                        } else {
                            tr(
                                "$activeName's turn…",
                                "$activeName oynuyor…",
                                "$activeName ist am Zug…",
                                "Tour de $activeName…",
                                "Turno de $activeName…",
                                "$activeName 的回合…"
                            )
                        },
                        color = if (canActNow) TextWhite else TextMuted,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canActNow && view.phase == TurnPhase.WAITING_FOR_ROLL) {
                        Button(
                            onClick = onRollDice,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = BgDeep),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.Rounded.Casino, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Roll", "Zar At", "Würfeln", "Lancer", "Tirar", "掷骰"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (canActNow && view.phase == TurnPhase.MOVING && selectedPoint != null) {
                        Button(
                            onClick = onQuickMove,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = BgDeep),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = tr("Quick", "Hızlı", "Schnell", "Rapide", "Rápido", "快走"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (canActNow && view.phase == TurnPhase.MOVING && view.canUndoTurnStep) {
                        Surface(
                            onClick = onUndoStep,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, null, tint = TextWhite, modifier = Modifier.size(14.dp))
                                Text(
                                    text = tr("Undo", "Geri Al", "Zurück", "Annuler", "Deshacer", "撤销"),
                                    color = TextWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (canActNow && view.phase == TurnPhase.BLOCKED_NO_MOVES) {
                        Button(
                            onClick = onPassBlockedTurn,
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRose, contentColor = Color.White),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text(
                                text = tr(
                                    "No Moves • Pass",
                                    "Gele • Pas",
                                    "Kein Zug • Weiter",
                                    "Bloqué • Passer",
                                    "Sin jugadas • Pasar",
                                    "无路可走 • 跳过"
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Rounded.SkipNext, null, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        // Local Player Compact Pill
        PlayerCompactPill(
            player = player,
            targetScore = targetScore,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RoundOrMatchFinishedDialog(
    view: PlayerGameView,
    summary: RoundResultSummary,
    isHostController: Boolean,
    onNextRound: () -> Unit,
    onNewMatch: () -> Unit,
    onLeaveBoard: () -> Unit
) {
    val didIWin = view.isPassAndPlay || summary.winnerSeat == view.mySeatIndex
    val title = when {
        summary.isMatchFinished && didIWin -> tr(
            "Match Won!",
            "Maçı Kazandın!",
            "Spiel gewonnen!",
            "Partie gagnée !",
            "¡Partida ganada!",
            "赢得比赛！"
        )
        summary.isMatchFinished -> tr(
            "Match Complete",
            "Maç Tamamlandı",
            "Spiel beendet",
            "Partie terminée",
            "Partida terminada",
            "比赛结束"
        )
        else -> tr(
            "Round ${summary.roundNumber} Complete",
            "El ${summary.roundNumber} Tamamlandı",
            "Runde ${summary.roundNumber} beendet",
            "Manche ${summary.roundNumber} terminée",
            "Ronda ${summary.roundNumber} completada",
            "第 ${summary.roundNumber} 局结束"
        )
    }

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = title,
                    color = AmberPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "${summary.winnerName} • ${summary.winType.uiLabel()}",
                    color = TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TavlaCheckerDisc(color = p.color, size = 18.dp)
                                Text(p.name, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "${p.matchScore} / ${summary.targetScore}",
                                color = if (p.seatIndex == summary.winnerSeat) AmberPrimary else TextMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                if (isHostController) {
                    Button(
                        onClick = if (summary.isMatchFinished) onNewMatch else onNextRound,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = BgDeep),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (summary.isMatchFinished) {
                                tr("New Match", "Yeni Maç", "Neues Spiel", "Nouvelle partie", "Nueva partida", "新比赛")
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
                    onClick = onLeaveBoard,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr("Leave Board", "Tahtadan Ayrıl", "Brett verlassen", "Quitter le plateau", "Salir del tablero", "离开棋盘"),
                        color = TextMuted
                    )
                }
            }
        }
    }
}

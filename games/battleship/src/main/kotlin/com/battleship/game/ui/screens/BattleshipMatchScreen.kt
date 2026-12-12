package com.battleship.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.i18n.tr
import com.battleship.game.model.BattleshipGameView
import com.battleship.game.model.MatchPhase
import com.battleship.game.model.PlacedShip
import com.battleship.game.model.PublicCommanderInfo
import com.battleship.game.model.ShotState
import com.battleship.game.model.uiNavalBotName
import com.battleship.game.ui.BattleshipSessionState
import com.battleship.game.ui.NavalSessionRole

private val BgDeep = Color(0xFF040A12)
private val BgMid = Color(0xFF091A2C)
private val OceanGridBg = Color(0xFF071626)
private val GlassSurface = Color(0xFF10263F)
private val GlassBorder = Color(0xFF1E3F66)
private val CyanSonar = Color(0xFF22D3EE)
private val EmeraldHit = Color(0xFF34D399)
private val CoralBlast = Color(0xFFF43F5E)
private val AmberFire = Color(0xFFFBBF24)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun BattleshipMatchScreen(
    state: BattleshipSessionState,
    view: BattleshipGameView,
    onSetupCellTap: (Int, Int) -> Unit,
    onSelectShip: (Int) -> Unit,
    onShuffleFleet: () -> Unit,
    onRotateShip: () -> Unit,
    onLockFleet: () -> Unit,
    onRadarShotTap: (Int, Int) -> Unit,
    onRevealCurtain: () -> Unit,
    onRematch: () -> Unit,
    onOpenRules: () -> Unit,
    onLeaveMatch: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgMid, BgDeep)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (view.phase == MatchPhase.FLEET_SETUP) {
            FleetSetupContent(
                state = state,
                view = view,
                onSetupCellTap = onSetupCellTap,
                onSelectShip = onSelectShip,
                onShuffleFleet = onShuffleFleet,
                onRotateShip = onRotateShip,
                onLockFleet = onLockFleet,
                onOpenRules = onOpenRules,
                onLeaveMatch = onLeaveMatch
            )
        } else {
            NavalBattleContent(
                state = state,
                view = view,
                onRadarShotTap = onRadarShotTap,
                onOpenRules = onOpenRules,
                onLeaveMatch = onLeaveMatch
            )
        }

        // Pass & Play Privacy Curtain
        val curtainSeat = state.passAndPlayCurtainSeat
        if (curtainSeat != null && view.phase != MatchPhase.GAME_OVER) {
            val nextNum = curtainSeat + 1
            val nextName = state.lobbySeats.getOrNull(curtainSeat)?.name ?: tr(
                "Commander $nextNum",
                "Komutan $nextNum",
                "Kommandant $nextNum",
                "Commandant $nextNum",
                "Comandante $nextNum",
                "指挥官 $nextNum"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDeep.copy(alpha = 0.97f))
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = GlassSurface,
                    border = BorderStroke(1.5.dp, CyanSonar.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Rounded.Radar, null, tint = CyanSonar, modifier = Modifier.size(36.dp))
                        Text(
                            text = tr(
                                "Pass Device",
                                "Cihazı Ver",
                                "Gerät weitergeben",
                                "Passez l'appareil",
                                "Pasa el dispositivo",
                                "请传递设备"
                            ),
                            color = TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = nextName,
                            color = TextWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Button(
                            onClick = onRevealCurtain,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSonar, contentColor = BgDeep),
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (view.phase == MatchPhase.FLEET_SETUP) {
                                    tr(
                                        "Deploy My Fleet",
                                        "Filomu Konuşlandır",
                                        "Meine Flotte aufstellen",
                                        "Déployer ma flotte",
                                        "Desplegar mi flota",
                                        "部署我的舰队"
                                    )
                                } else {
                                    tr(
                                        "Open Radar",
                                        "Radarı Aç",
                                        "Radar öffnen",
                                        "Ouvrir le radar",
                                        "Abrir radar",
                                        "打开雷达"
                                    )
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        if (view.phase == MatchPhase.GAME_OVER && view.winnerSeat != null) {
            NavalVictoryDialog(
                view = view,
                canRematch = state.role != NavalSessionRole.BLUETOOTH_CLIENT,
                onRematch = onRematch,
                onLeaveMatch = onLeaveMatch
            )
        }
    }
}

@Composable
private fun FleetSetupContent(
    state: BattleshipSessionState,
    view: BattleshipGameView,
    onSetupCellTap: (Int, Int) -> Unit,
    onSelectShip: (Int) -> Unit,
    onShuffleFleet: () -> Unit,
    onRotateShip: () -> Unit,
    onLockFleet: () -> Unit,
    onOpenRules: () -> Unit,
    onLeaveMatch: () -> Unit
) {
    val commanderFallback = tr("Commander", "Komutan", "Kommandant", "Commandant", "Comandante", "指挥官")
    val activeName = if (state.role == NavalSessionRole.PASS_AND_PLAY) {
        state.lobbySeats.getOrNull(state.activeSetupSeat)?.name ?: commanderFallback
    } else {
        state.playerName.ifBlank { commanderFallback }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onLeaveMatch,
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

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = tr(
                        "Deploy Fleet",
                        "Filoyu Konuşlandır",
                        "Flotte aufstellen",
                        "Déployer la flotte",
                        "Desplegar flota",
                        "部署舰队"
                    ),
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = tr(
                        "$activeName • Tap ship or water",
                        "$activeName • Gemiye veya suya dokun",
                        "$activeName • Schiff oder Wasser antippen",
                        "$activeName • Touchez navire ou eau",
                        "$activeName • Toca barco o agua",
                        "$activeName • 点击舰船或水域"
                    ),
                    color = TextMuted,
                    fontSize = 12.sp
                )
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

        // Ship Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            state.draftShips.forEach { ship ->
                val selected = ship.id == state.selectedShipId
                val shipUiLabel = view.preset.uiShipNameFor(ship.id, ship.name)
                Surface(
                    onClick = { onSelectShip(ship.id) },
                    shape = CircleShape,
                    color = if (selected) CyanSonar.copy(alpha = 0.20f) else GlassSurface,
                    border = BorderStroke(1.dp, if (selected) CyanSonar else GlassBorder)
                ) {
                    Text(
                        text = "$shipUiLabel (${ship.size})",
                        color = if (selected) CyanSonar else TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Interactive Ocean Deployment Grid
        NavalOceanGrid(
            gridSize = view.gridSize,
            ships = state.draftShips,
            selectedShipId = state.selectedShipId,
            shots = null,
            lastShotRow = null,
            lastShotCol = null,
            accentBorder = CyanSonar,
            enabled = !state.waitingForOpponentSetup,
            onCellTap = onSetupCellTap,
            modifier = Modifier.fillMaxWidth()
        )

        // Bottom Controls: Shuffle + Rotate + Lock Fleet
        if (state.waitingForOpponentSetup) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = CyanSonar, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                    Text(
                        tr(
                            "Fleet locked • Waiting for opponent…",
                            "Filo kilitlendi • Rakip bekleniyor…",
                            "Flotte bereit • Warten auf Gegner…",
                            "Flotte verrouillée • En attente de l'adversaire…",
                            "Flota lista • Esperando al rival…",
                            "舰队已锁定 • 等待对手…"
                        ),
                        color = TextWhite,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onShuffleFleet,
                        shape = CircleShape,
                        color = GlassSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = TextWhite, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                tr("Shuffle", "Karıştır", "Mischen", "Mélanger", "Mezclar", "随机"),
                                color = TextWhite,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = onRotateShip,
                        shape = CircleShape,
                        color = GlassSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.RotateRight, null, tint = CyanSonar, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                tr("Rotate", "Döndür", "Drehen", "Pivoter", "Rotar", "旋转"),
                                color = CyanSonar,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Button(
                    onClick = onLockFleet,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanSonar, contentColor = BgDeep),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.role == NavalSessionRole.PASS_AND_PLAY && state.activeSetupSeat == 0) {
                            tr(
                                "Lock Player 1 Fleet",
                                "1. Oyuncu Filosunu Kilitle",
                                "Flotte von Spieler 1 sperren",
                                "Verrouiller la flotte Joueur 1",
                                "Fijar flota del Jugador 1",
                                "锁定玩家 1 舰队"
                            )
                        } else {
                            tr(
                                "Ready for Battle",
                                "Savaşa Hazır",
                                "Bereit zum Gefecht",
                                "Prêt au combat",
                                "Listo para la batalla",
                                "准备开战"
                            )
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun NavalBattleContent(
    state: BattleshipSessionState,
    view: BattleshipGameView,
    onRadarShotTap: (Int, Int) -> Unit,
    onOpenRules: () -> Unit,
    onLeaveMatch: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val isMyTurn = view.phase == MatchPhase.BATTLE &&
        (view.isPassAndPlay || view.currentTurnSeat == view.mySeatIndex)

    var showMyFleetTab by remember { mutableStateOf(false) }

    // Automatically show Attack Radar when it becomes the local player's turn!
    LaunchedEffect(view.currentTurnSeat, view.mySeatIndex, view.isPassAndPlay) {
        if (view.isPassAndPlay || view.currentTurnSeat == view.mySeatIndex) {
            showMyFleetTab = false
        }
    }

    val c0 = view.commanders.getOrNull(0)
    val c1 = view.commanders.getOrNull(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Minimal Top Bar + View Mode Switcher (Attack Radar <-> My Fleet)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onLeaveMatch,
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

            // Segmented Radar / My Fleet Switcher
            Surface(
                shape = CircleShape,
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        onClick = { showMyFleetTab = false },
                        shape = CircleShape,
                        color = if (!showMyFleetTab) CyanSonar else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Radar,
                                null,
                                tint = if (!showMyFleetTab) BgDeep else TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tr(
                                    "Enemy Radar",
                                    "Düşman Radarı",
                                    "Feind-Radar",
                                    "Radar ennemi",
                                    "Radar enemigo",
                                    "敌方雷达"
                                ),
                                color = if (!showMyFleetTab) BgDeep else TextMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = { showMyFleetTab = true },
                        shape = CircleShape,
                        color = if (showMyFleetTab) EmeraldHit else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DirectionsBoat,
                                null,
                                tint = if (showMyFleetTab) BgDeep else TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tr(
                                    "My Fleet",
                                    "Filom",
                                    "Meine Flotte",
                                    "Ma flotte",
                                    "Mi flota",
                                    "我的舰队"
                                ),
                                color = if (showMyFleetTab) BgDeep else TextMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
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

        // 2. Dual Commander Fleet Scoreboard
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (c0 != null) {
                CommanderStatusCard(
                    commander = c0,
                    accent = CyanSonar,
                    bonusShot = c0.isCurrentTurn && view.bonusShotActive,
                    modifier = Modifier.weight(1f)
                )
            }
            if (c1 != null) {
                CommanderStatusCard(
                    commander = c1,
                    accent = EmeraldHit,
                    bonusShot = c1.isCurrentTurn && view.bonusShotActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Full-Size Tactical Radar / Ocean Grid
        if (!showMyFleetTab) {
            NavalOceanGrid(
                gridSize = view.gridSize,
                ships = view.sunkEnemyShips,
                selectedShipId = null,
                shots = view.enemyRadar,
                lastShotRow = view.lastShotRow,
                lastShotCol = view.lastShotCol,
                accentBorder = if (isMyTurn) CyanSonar else GlassBorder,
                enabled = isMyTurn,
                onCellTap = { r, c ->
                    if (view.enemyRadar[r][c] == ShotState.UNTARGETED) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRadarShotTap(r, c)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            NavalOceanGrid(
                gridSize = view.gridSize,
                ships = view.myShips,
                selectedShipId = null,
                shots = view.incomingShotsOnMe,
                lastShotRow = view.lastShotRow,
                lastShotCol = view.lastShotCol,
                accentBorder = EmeraldHit,
                enabled = false,
                onCellTap = { _, _ -> },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 4. Enemy Ship Health Chips + Turn Pill
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                view.enemyFleetHealth.forEach { badge ->
                    val shipUiLabel = view.preset.uiShipNameFor(badge.id, badge.name)
                    Surface(
                        shape = CircleShape,
                        color = if (badge.isSunk) CoralBlast.copy(alpha = 0.16f) else GlassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (badge.isSunk) CoralBlast.copy(alpha = 0.5f) else GlassBorder
                        )
                    ) {
                        Text(
                            text = "$shipUiLabel (${badge.size})",
                            color = if (badge.isSunk) CoralBlast else TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (badge.isSunk) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            val activeCommander = view.commanders.getOrNull(view.currentTurnSeat)
            val activeName = if (activeCommander != null) {
                if (activeCommander.isBot) uiNavalBotName(activeCommander.name) else activeCommander.name
            } else {
                tr("Commander", "Komutan", "Kommandant", "Commandant", "Comandante", "指挥官")
            }
            val directHitLabel = tr(
                "Direct Hit!",
                "Tam İsabet!",
                "Volltreffer!",
                "Touché !",
                "¡Impacto directo!",
                "直接命中！"
            )
            val fireAgainLabel = tr(
                "Fire again!",
                "Tekrar ateş et!",
                "Noch einmal feuern!",
                "Tirez encore !",
                "¡Dispara de nuevo!",
                "再次开火！"
            )
            val bannerText = when {
                isMyTurn && view.bonusShotActive -> "${view.lastShotBanner ?: directHitLabel} • $fireAgainLabel"
                isMyTurn -> tr(
                    "$activeName's turn • Tap enemy radar to fire",
                    "Sıra: $activeName • Ateş etmek için düşman radarına dokun",
                    "$activeName ist dran • Feind-Radar zum Feuern antippen",
                    "Tour de $activeName • Touchez le radar ennemi pour tirer",
                    "Turno de $activeName • Toca el radar enemigo para disparar",
                    "$activeName 的回合 • 点击敌方雷达开火"
                )
                else -> tr(
                    "$activeName is aiming…",
                    "$activeName nişan alıyor…",
                    "$activeName zielt…",
                    "$activeName vise…",
                    "$activeName está apuntando…",
                    "$activeName 正在瞄准…"
                )
            }
            val pillColor = if (view.bonusShotActive && isMyTurn) AmberFire else if (isMyTurn) CyanSonar else TextMuted

            Surface(
                shape = CircleShape,
                color = pillColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, pillColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = bannerText,
                    color = pillColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CommanderStatusCard(
    commander: PublicCommanderInfo,
    accent: Color,
    bonusShot: Boolean,
    modifier: Modifier = Modifier
) {
    val active = commander.isCurrentTurn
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
                    text = if (commander.isBot) uiNavalBotName(commander.name) else commander.name,
                    color = TextWhite,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (bonusShot) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, null, tint = AmberFire, modifier = Modifier.size(12.dp))
                        Text(
                            text = tr("STREAK", "SERİ", "SERIE", "SÉRIE", "RACHA", "连击"),
                            color = AmberFire,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Text(
                        text = tr(
                            "${commander.shipsRemaining}/${commander.totalShips} ships",
                            "${commander.shipsRemaining}/${commander.totalShips} gemi",
                            "${commander.shipsRemaining}/${commander.totalShips} Schiffe",
                            "${commander.shipsRemaining}/${commander.totalShips} navires",
                            "${commander.shipsRemaining}/${commander.totalShips} barcos",
                            "${commander.shipsRemaining}/${commander.totalShips} 艘舰船"
                        ),
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Text(
                text = "${commander.shipsRemaining}",
                color = accent,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun NavalOceanGrid(
    gridSize: Int,
    ships: List<PlacedShip>,
    selectedShipId: Int?,
    shots: List<List<ShotState>>?,
    lastShotRow: Int?,
    lastShotCol: Int?,
    accentBorder: Color,
    enabled: Boolean,
    onCellTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(20.dp),
        color = OceanGridBg,
        border = BorderStroke(2.dp, accentBorder.copy(alpha = 0.6f)),
        shadowElevation = 10.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Canvas Layer: Subtle Sonar Grid, Rounded Steel Ship Hulls & Shot Markers
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / gridSize
                val cellH = size.height / gridSize

                // Checkerboard subtle water tint
                for (r in 0 until gridSize) {
                    for (c in 0 until gridSize) {
                        if ((r + c) % 2 == 0) {
                            drawRect(
                                color = Color.White.copy(alpha = 0.02f),
                                topLeft = Offset(c * cellW, r * cellH),
                                size = Size(cellW, cellH)
                            )
                        }
                    }
                }

                // Grid lines
                for (i in 1 until gridSize) {
                    drawLine(
                        color = CyanSonar.copy(alpha = 0.12f),
                        start = Offset(i * cellW, 0f),
                        end = Offset(i * cellW, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = CyanSonar.copy(alpha = 0.12f),
                        start = Offset(0f, i * cellH),
                        end = Offset(size.width, i * cellH),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Steel Ship Capsules
                for (ship in ships) {
                    val isSelected = ship.id == selectedShipId
                    val pad = minOf(cellW, cellH) * 0.14f
                    val topLeft = Offset(ship.col * cellW + pad, ship.row * cellH + pad)
                    val hullW = (if (ship.horizontal) ship.size * cellW else cellW) - pad * 2
                    val hullH = (if (ship.horizontal) cellH else ship.size * cellH) - pad * 2
                    val radius = minOf(hullW, hullH) / 2f

                    val isSunkHull = shots != null && ship.occupiedCells().all { (sr, sc) ->
                        shots[sr][sc] == ShotState.SUNK
                    }

                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = if (isSunkHull) {
                                listOf(Color(0xFF4C1D24), Color(0xFF2D1016))
                            } else {
                                listOf(Color(0xFF64748B), Color(0xFF334155))
                            },
                            start = topLeft,
                            end = Offset(topLeft.x + hullW, topLeft.y + hullH)
                        ),
                        topLeft = topLeft,
                        size = Size(hullW, hullH),
                        cornerRadius = CornerRadius(radius, radius)
                    )

                    drawRoundRect(
                        color = when {
                            isSelected -> CyanSonar
                            isSunkHull -> CoralBlast.copy(alpha = 0.8f)
                            else -> Color(0xFF94A3B8).copy(alpha = 0.65f)
                        },
                        topLeft = topLeft,
                        size = Size(hullW, hullH),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = if (isSelected) 2.5.dp.toPx() else 1.3.dp.toPx())
                    )

                    // Subtle deck turrets on un-sunk ships
                    if (!isSunkHull) {
                        for ((sr, sc) in ship.occupiedCells()) {
                            drawCircle(
                                color = Color(0xFF1E293B).copy(alpha = 0.65f),
                                radius = minOf(cellW, cellH) * 0.13f,
                                center = Offset((sc + 0.5f) * cellW, (sr + 0.5f) * cellH)
                            )
                        }
                    }
                }

                // Shot Markers (Miss Ripples + Hit/Sunk Crosshairs)
                if (shots != null) {
                    for (r in 0 until gridSize) {
                        for (c in 0 until gridSize) {
                            val st = shots[r][c]
                            val center = Offset((c + 0.5f) * cellW, (r + 0.5f) * cellH)
                            val unit = minOf(cellW, cellH)
                            val isLast = lastShotRow == r && lastShotCol == c

                            if (isLast) {
                                drawRect(
                                    color = Color.White.copy(alpha = 0.14f),
                                    topLeft = Offset(c * cellW, r * cellH),
                                    size = Size(cellW, cellH)
                                )
                            }

                            when (st) {
                                ShotState.UNTARGETED -> Unit
                                ShotState.MISS -> {
                                    drawCircle(
                                        color = CyanSonar.copy(alpha = 0.30f),
                                        radius = unit * 0.24f,
                                        center = center,
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )
                                    drawCircle(
                                        color = TextMuted.copy(alpha = 0.65f),
                                        radius = unit * 0.09f,
                                        center = center
                                    )
                                }

                                ShotState.HIT, ShotState.SUNK -> {
                                    val blastColor = if (st == ShotState.SUNK) CoralBlast else AmberFire
                                    drawCircle(
                                        color = blastColor.copy(alpha = 0.28f),
                                        radius = unit * 0.34f,
                                        center = center
                                    )
                                    val arm = unit * 0.22f
                                    drawLine(
                                        color = blastColor,
                                        start = Offset(center.x - arm, center.y - arm),
                                        end = Offset(center.x + arm, center.y + arm),
                                        strokeWidth = 2.6.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = blastColor,
                                        start = Offset(center.x + arm, center.y - arm),
                                        end = Offset(center.x - arm, center.y + arm),
                                        strokeWidth = 2.6.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Touch Hit-Target Grid Overlay
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until gridSize) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        for (c in 0 until gridSize) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable(enabled = enabled) { onCellTap(r, c) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavalVictoryDialog(
    view: BattleshipGameView,
    canRematch: Boolean,
    onRematch: () -> Unit,
    onLeaveMatch: () -> Unit
) {
    val winnerIdx = view.winnerSeat ?: 0
    val winner = view.commanders.getOrNull(winnerIdx)
    val accent = if (winnerIdx == 0) CyanSonar else EmeraldHit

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
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = accent, modifier = Modifier.size(28.dp))
                }

                val winnerName = if (winner != null) {
                    if (winner.isBot) uiNavalBotName(winner.name) else winner.name
                } else {
                    tr("Commander", "Komutan", "Kommandant", "Commandant", "Comandante", "指挥官")
                }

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
                Text(
                    text = tr(
                        "Enemy fleet completely sunk",
                        "Düşman filosu tamamen batırıldı",
                        "Gegnerische Flotte vollständig versenkt",
                        "Flotte ennemie entièrement coulée",
                        "Flota enemiga completamente hundida",
                        "敌方舰队已全部击沉"
                    ),
                    color = TextMuted,
                    fontSize = 13.5.sp
                )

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
                    onClick = onLeaveMatch,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("Leave Sea", "Denizden Ayrıl", "See verlassen", "Quitter la mer", "Salir del mar", "离开海域"),
                        color = TextMuted
                    )
                }
            }
        }
    }
}

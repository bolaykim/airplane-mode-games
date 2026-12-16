package com.airplanemodegames.hub

import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.window.Dialog
import com.airplanemodegames.ads.AdConfig
import com.airplanemodegames.ads.AdManager
import com.airplanemodegames.ads.AppThemeSkin
import com.airplanemodegames.ads.RewardStore
import com.airplanemodegames.ads.TableSkin
import com.airplanemodegames.i18n.AppLanguage
import com.airplanemodegames.i18n.LanguageManager
import com.airplanemodegames.i18n.rememberAppLanguage
import com.airplanemodegames.i18n.tr
import com.airplanemodegames.i18n.trText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private val BgDeep = Color(0xFF060A14)
private val BgMid = Color(0xFF0D1528)
private val SurfaceGlass = Color(0xFF141E36)
private val IvoryWhite = Color(0xFFF8FAFC)
private val SlateMuted = Color(0xFF94A3B8)
private val GoldAccent = Color(0xFFF59E0B)
private val TealBt = Color(0xFF14B8A6)

private enum class GameKind { OKEY, TAVLA, DIRTY_SEVEN, MINESWEEPER, SUDOKU, BATTLESHIP }

private data class GameTile(
    val kind: GameKind,
    val gradientStart: Color,
    val gradientEnd: Color,
    val accent: Color,
    val supportsBt: Boolean,
    val wideSpan: Boolean = false,
    val activityClass: Class<out Activity>
) {
    fun localizedTitle(lang: AppLanguage): String = when (kind) {
        GameKind.OKEY -> trText(
            en = "Okey",
            tr = "Okey",
            de = "Okey",
            fr = "Okey",
            es = "Okey",
            zh = "奥凯拉米",
            lang = lang
        )
        GameKind.TAVLA -> trText(
            en = "Tavla",
            tr = "Tavla",
            de = "Tavla",
            fr = "Tavla",
            es = "Tavla",
            zh = "双陆棋",
            lang = lang
        )
        GameKind.DIRTY_SEVEN -> trText(
            en = "Dirty Seven",
            tr = "Pis Yedili",
            de = "Dirty Seven",
            fr = "Sept Sale",
            es = "Siete Sucio",
            zh = "疯狂七",
            lang = lang
        )
        GameKind.MINESWEEPER -> trText(
            en = "Minesweeper",
            tr = "Mayın Tarlası",
            de = "Minesweeper",
            fr = "Démineur",
            es = "Buscaminas",
            zh = "扫雷",
            lang = lang
        )
        GameKind.SUDOKU -> trText(
            en = "Sudoku",
            tr = "Sudoku",
            de = "Sudoku",
            fr = "Sudoku",
            es = "Sudoku",
            zh = "数独",
            lang = lang
        )
        GameKind.BATTLESHIP -> trText(
            en = "Battleship",
            tr = "Amiral Battı",
            de = "Schiffe Versenken",
            fr = "Bataille Navale",
            es = "Batalla Naval",
            zh = "海战棋",
            lang = lang
        )
    }

    fun localizedTag(lang: AppLanguage): String = when (kind) {
        GameKind.OKEY -> trText(
            en = "Tile Rummy",
            tr = "Klasik Taş Oyunu",
            de = "Stein-Rommé",
            fr = "Rami de Tuiles",
            es = "Rummy de Fichas",
            zh = "经典麻将拉米",
            lang = lang
        )
        GameKind.TAVLA -> trText(
            en = "Backgammon",
            tr = "Klasik Zar & Pul",
            de = "Backgammon",
            fr = "Backgammon",
            es = "Backgammon",
            zh = "经典西洋双陆棋",
            lang = lang
        )
        GameKind.DIRTY_SEVEN -> trText(
            en = "Card Clash",
            tr = "Kart Kapışması",
            de = "Kartenduell",
            fr = "Duel de Cartes",
            es = "Duelo de Cartas",
            zh = "策略纸牌对战",
            lang = lang
        )
        GameKind.MINESWEEPER -> trText(
            en = "Grid & Duel",
            tr = "Izgara & Düello",
            de = "Raster & Duell",
            fr = "Grille & Duel",
            es = "Cuadrícula y Duelo",
            zh = "排雷与双人对决",
            lang = lang
        )
        GameKind.SUDOKU -> trText(
            en = "9×9 Logic & Duel",
            tr = "9×9 Mantık & Düello",
            de = "9×9 Logik & Duell",
            fr = "Logique 9×9 & Duel",
            es = "Lógica 9×9 y Duelo",
            zh = "9×9 逻辑与对决",
            lang = lang
        )
        GameKind.BATTLESHIP -> trText(
            en = "Naval Radar",
            tr = "Deniz Radarı",
            de = "Marine-Radar",
            fr = "Radar Naval",
            es = "Radar Naval",
            zh = "深海雷达海战",
            lang = lang
        )
    }

    fun localizedPlayers(lang: AppLanguage): String = when (kind) {
        GameKind.OKEY -> trText("1–4P", "1–4K", "1–4Sp", "1–4J", "1–4J", "1–4人", lang)
        GameKind.DIRTY_SEVEN -> trText("2–4P", "2–4K", "2–4Sp", "2–4J", "2–4J", "2–4人", lang)
        GameKind.TAVLA,
        GameKind.MINESWEEPER,
        GameKind.SUDOKU,
        GameKind.BATTLESHIP -> trText("1–2P", "1–2K", "1–2Sp", "1–2J", "1–2J", "1–2人", lang)
    }
}

private val hubGames = listOf(
    GameTile(
        kind = GameKind.OKEY,
        gradientStart = Color(0xFF133A2C),
        gradientEnd = Color(0xFF0A1F18),
        accent = Color(0xFFFBBF24),
        supportsBt = true,
        activityClass = com.okey.game.MainActivity::class.java
    ),
    GameTile(
        kind = GameKind.TAVLA,
        gradientStart = Color(0xFF3B1D1A),
        gradientEnd = Color(0xFF1F0F10),
        accent = Color(0xFFFB923C),
        supportsBt = true,
        activityClass = com.tavla.game.MainActivity::class.java
    ),
    GameTile(
        kind = GameKind.DIRTY_SEVEN,
        gradientStart = Color(0xFF172554),
        gradientEnd = Color(0xFF0B132B),
        accent = Color(0xFF38BDF8),
        supportsBt = true,
        activityClass = com.dirtyseven.game.MainActivity::class.java
    ),
    GameTile(
        kind = GameKind.MINESWEEPER,
        gradientStart = Color(0xFF132E35),
        gradientEnd = Color(0xFF09191E),
        accent = Color(0xFF2DD4BF),
        supportsBt = true,
        activityClass = com.minesweeper.app.MainActivity::class.java
    ),
    GameTile(
        kind = GameKind.SUDOKU,
        gradientStart = Color(0xFF231645),
        gradientEnd = Color(0xFF100A26),
        accent = Color(0xFFA78BFA),
        supportsBt = true,
        wideSpan = false,
        activityClass = com.sudoku.game.MainActivity::class.java
    ),
    GameTile(
        kind = GameKind.BATTLESHIP,
        gradientStart = Color(0xFF0C2A43),
        gradientEnd = Color(0xFF061524),
        accent = Color(0xFF22D3EE),
        supportsBt = true,
        wideSpan = false,
        activityClass = com.battleship.game.MainActivity::class.java
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.init(this)
        RewardStore.init(this)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = GoldAccent,
                    background = BgDeep,
                    surface = SurfaceGlass,
                    onBackground = IvoryWhite,
                    onSurface = IvoryWhite
                )
            ) {
                AirplaneModeHubScreen()
            }
        }
    }
}

@Composable
private fun AirplaneModeHubScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentLanguage = rememberAppLanguage()
    val activeTheme by RewardStore.selectedTheme.collectAsState()
    var isBluetoothOn by remember { mutableStateOf(checkBt(context)) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val themeBgDeep = Color(activeTheme.bgDeepArgb)
    val themeBgMid = Color(activeTheme.bgMidArgb)
    val themeAccent = Color(activeTheme.accentArgb)
    val themeGlow = Color(activeTheme.glowArgb)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isBluetoothOn = checkBt(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(themeBgMid, themeBgDeep)))
    ) {
        // Soft ambient glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(themeGlow.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.12f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.2f, size.height * 0.12f),
                radius = size.width * 0.7f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(themeAccent.copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.35f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.35f),
                radius = size.width * 0.65f
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                HubTopHeader(
                    isBluetoothOn = isBluetoothOn,
                    currentLanguage = currentLanguage,
                    onOpenSettings = { showSettingsDialog = true }
                )
            }

            items(
                items = hubGames,
                key = { it.kind.name },
                span = { game -> GridItemSpan(if (game.wideSpan) 2 else 1) }
            ) { game ->
                BentoGameCard(
                    game = game,
                    language = currentLanguage,
                    onClick = {
                        context.startActivity(Intent(context, game.activityClass))
                    }
                )
            }
        }

        if (showSettingsDialog) {
            HubSettingsDialog(
                currentLanguage = currentLanguage,
                onSelectLanguage = { lang ->
                    LanguageManager.setLanguage(context, lang)
                },
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}

private fun checkBt(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    manager?.adapter?.isEnabled == true
}.getOrDefault(false)

@Composable
private fun HubTopHeader(
    isBluetoothOn: Boolean,
    currentLanguage: AppLanguage,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.06f),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AirplanemodeActive,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(
                            en = "OFFLINE SUITE",
                            tr = "ÇEVRİMDIŞI PAKET",
                            de = "OFFLINE-SUITE",
                            fr = "SUITE HORS LIGNE",
                            es = "SUITE SIN CONEXIÓN",
                            zh = "离线游戏合集"
                        ),
                        color = IvoryWhite.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (isBluetoothOn) TealBt.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f),
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (isBluetoothOn) TealBt.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.08f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isBluetoothOn) TealBt else SlateMuted)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBluetoothOn) {
                                tr("BT On", "BT Açık", "BT An", "BT Activé", "BT Activo", "蓝牙开")
                            } else {
                                tr("BT Off", "BT Kapalı", "BT Aus", "BT Désactivé", "BT Inactivo", "蓝牙关")
                            },
                            color = if (isBluetoothOn) TealBt else SlateMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    onClick = onOpenSettings,
                    color = SurfaceGlass.copy(alpha = 0.92f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = tr(
                                en = "Settings",
                                tr = "Ayarlar",
                                de = "Einstellungen",
                                fr = "Paramètres",
                                es = "Ajustes",
                                zh = "设置"
                            ),
                            tint = GoldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = currentLanguage.badge,
                            color = IvoryWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = tr(
                en = "Airplane Mode",
                tr = "Uçak Modu",
                de = "Flugmodus",
                fr = "Mode Avion",
                es = "Modo Avión",
                zh = "飞行模式"
            ),
            color = IvoryWhite,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = tr(
                en = "Pick a game to play solo or nearby",
                tr = "Tek başına veya yakındaki arkadaşlarınla oynamak için bir oyun seç",
                de = "Wähle ein Spiel für Solo- oder lokale Mehrspieler-Runden",
                fr = "Choisissez un jeu pour jouer seul ou à proximité",
                es = "Elige un juego para jugar solo o cerca",
                zh = "选择一款游戏，单人畅玩或与附近好友联机"
            ),
            color = SlateMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun HubSettingsDialog(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = SurfaceGlass,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            val context = LocalContext.current
            val activity = context as? Activity
            val interstitialReady by AdManager.isInterstitialReady.collectAsState()
            val rewardedReady by AdManager.isRewardedReady.collectAsState()
            val unlockedThemes by RewardStore.unlockedThemes.collectAsState()
            val selectedTheme by RewardStore.selectedTheme.collectAsState()
            val unlockedSkins by RewardStore.unlockedTableSkins.collectAsState()
            val selectedSkin by RewardStore.selectedTableSkin.collectAsState()
            val flightPassExpiresAt by RewardStore.flightPassExpiresAtMillis.collectAsState()
            var selectedTab by remember { mutableStateOf(0) } // 0 = Language, 1 = Themes & Rewards

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(GoldAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = tr(
                                en = "Settings",
                                tr = "Ayarlar",
                                de = "Einstellungen",
                                fr = "Paramètres",
                                es = "Ajustes",
                                zh = "设置"
                            ),
                            color = IvoryWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = SlateMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Segmented 2-tab pill: Language | Rewards & Themes
                Surface(
                    shape = CircleShape,
                    color = BgDeep.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(
                            0 to tr("Language", "Dil", "Sprache", "Langue", "Idioma", "语言"),
                            1 to tr("Themes & Pass", "Temalar & Pas", "Themes & Pass", "Thèmes & Pass", "Temas y Pase", "主题与免广告")
                        ).forEach { (idx, label) ->
                            val active = selectedTab == idx
                            Surface(
                                onClick = { selectedTab = idx },
                                shape = CircleShape,
                                color = if (active) GoldAccent else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) BgDeep else SlateMuted,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (selectedTab == 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr(
                                en = "Language",
                                tr = "Dil Seçimi",
                                de = "Sprache",
                                fr = "Langue",
                                es = "Idioma",
                                zh = "语言选择"
                            ),
                            color = IvoryWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = tr(
                            en = "Applies across the landing page and every hosted game",
                            tr = "Ana ekran ve tüm oyunların dilini değiştirir",
                            de = "Gilt für die Startseite und alle enthaltenen Spiele",
                            fr = "S'applique à l'accueil et à tous les jeux inclus",
                            es = "Se aplica a la página principal y a todos los juegos",
                            zh = "同时更改主界面与所有内置游戏的显示语言"
                        ),
                        color = SlateMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 3.dp, bottom = 12.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == currentLanguage
                            Surface(
                                onClick = { onSelectLanguage(lang) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    GoldAccent.copy(alpha = 0.16f)
                                } else {
                                    BgDeep.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) GoldAccent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) GoldAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.07f)
                                        ) {
                                            Text(
                                                text = lang.badge,
                                                color = if (selected) GoldAccent else SlateMuted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = lang.nativeName,
                                                color = IvoryWhite,
                                                fontSize = 14.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                            )
                                            if (lang.nativeName != lang.englishName) {
                                                Text(
                                                    text = lang.englishName,
                                                    color = SlateMuted,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }

                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(GoldAccent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = BgDeep,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val offlineToast = tr(
                        en = "Connect to the internet to watch a rewarded ad",
                        tr = "Ödüllü reklam izlemek için internete bağlanın",
                        de = "Verbinde dich mit dem Internet, um eine Belohnungsanzeige zu sehen",
                        fr = "Connectez-vous à Internet pour regarder une pub récompensée",
                        es = "Conéctate a internet para ver un anuncio con recompensa",
                        zh = "请连接网络以观看激励广告"
                    )
                    val watchAdLabel = tr("Watch Ad", "Reklam İzle", "Anzeige", "Voir Pub", "Ver Anuncio", "看广告解锁")

                    // 1. 24-Hour Ad-Free Flight Pass
                    val passActive = flightPassExpiresAt > System.currentTimeMillis()
                    val remMins = RewardStore.remainingFlightPassMinutes()
                    val remHours = remMins / 60
                    val remModMins = remMins % 60
                    Surface(
                        onClick = {
                            if (!passActive && activity != null) {
                                AdManager.showRewardedAd(
                                    activity = activity,
                                    onRewardEarned = { _, _ ->
                                        RewardStore.activateFlightPass24h(context)
                                        Toast.makeText(
                                            context,
                                            trText(
                                                "24h Ad-Free Flight Pass activated!",
                                                "24 Saatlik Reklamsız Uçuş Pası aktif!",
                                                "24-Std.-Werbefrei-Pass aktiviert!",
                                                "Pass Vol sans pub 24h activé !",
                                                "¡Pase de Vuelo sin anuncios 24h activado!",
                                                "24小时免广告飞行通行证已激活！"
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onUnavailable = {
                                        Toast.makeText(context, offlineToast, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (passActive) TealBt.copy(alpha = 0.16f) else GoldAccent.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            if (passActive) TealBt.copy(alpha = 0.6f) else GoldAccent.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = if (passActive) TealBt else GoldAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = tr(
                                            "24h Ad-Free Flight Pass",
                                            "24s Reklamsız Uçuş Pası",
                                            "24h Werbefrei-Flugpass",
                                            "Pass Vol 24h Sans Pub",
                                            "Pase de Vuelo 24h Sin Anuncios",
                                            "24小时免广告飞行通行证"
                                        ),
                                        color = IvoryWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (passActive) {
                                            tr(
                                                "Active • ${remHours}h ${remModMins}m left",
                                                "Aktif • ${remHours}s ${remModMins}dk kaldı",
                                                "Aktiv • noch ${remHours}h ${remModMins}m",
                                                "Actif • ${remHours}h ${remModMins}m restantes",
                                                "Activo • quedan ${remHours}h ${remModMins}m",
                                                "生效中 • 剩余 ${remHours}小时${remModMins}分"
                                            )
                                        } else {
                                            tr(
                                                "Skip between-match ads for 24h",
                                                "24 saat boyunca maç arası reklam yok",
                                                "24h keine Werbung zwischen Spielen",
                                                "Sans pub entre les parties pendant 24h",
                                                "Sin anuncios entre partidas por 24h",
                                                "24小时内免除局间插屏广告"
                                            )
                                        },
                                        color = if (passActive) TealBt else SlateMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (passActive) TealBt else GoldAccent
                            ) {
                                Text(
                                    text = if (passActive) "✓" else watchAdLabel,
                                    color = BgDeep,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Hub Background Themes
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("Hub Theme", "Ana Ekran Teması", "Hub-Design", "Thème d'accueil", "Tema Principal", "主界面主题"),
                            color = IvoryWhite,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        AppThemeSkin.entries.forEach { theme ->
                            val unlocked = theme in unlockedThemes
                            val active = theme == selectedTheme
                            val themeName = when (theme) {
                                AppThemeSkin.MIDNIGHT_COCKPIT -> tr("Midnight Cockpit", "Gece Kokpiti", "Mitternachts-Cockpit", "Cockpit Minuit", "Cabina Medianoche", "午夜驾驶舱")
                                AppThemeSkin.SUNSET_WINDOW -> tr("Sunset Window", "Gün Batımı", "Sonnenuntergang", "Coucher de Soleil", "Atardecer", "日落舷窗")
                                AppThemeSkin.EMERALD_CASINO -> tr("Emerald Velvet", "Zümrüt Kadife", "Smaragd-Samt", "Velours Émeraude", "Terciopelo Esmeralda", "翡翠丝绒")
                                AppThemeSkin.AURORA_BOREALIS -> tr("Aurora Borealis", "Kuzey Işıkları", "Polarlicht", "Aurore Boréale", "Aurora Boreal", "极光幻境")
                                AppThemeSkin.WARM_WALNUT -> tr("Warm Walnut", "Sıcak Ceviz", "Warmer Nussbaum", "Noyer Chaleureux", "Nogal Cálido", "温润胡桃木")
                            }
                            Surface(
                                onClick = {
                                    if (unlocked) {
                                        RewardStore.selectTheme(context, theme)
                                    } else if (activity != null) {
                                        AdManager.showRewardedAd(
                                            activity = activity,
                                            onRewardEarned = { _, _ ->
                                                RewardStore.unlockAndSelectTheme(context, theme)
                                            },
                                            onUnavailable = {
                                                Toast.makeText(context, offlineToast, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) Color(theme.accentArgb).copy(alpha = 0.16f) else BgDeep.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) Color(theme.accentArgb).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(theme.bgMidArgb), Color(theme.accentArgb))
                                                    )
                                                )
                                        )
                                        Text(
                                            text = themeName,
                                            color = IvoryWhite,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                    if (active) {
                                        Icon(Icons.Rounded.Check, null, tint = Color(theme.accentArgb), modifier = Modifier.size(18.dp))
                                    } else if (!unlocked) {
                                        Surface(shape = CircleShape, color = GoldAccent.copy(alpha = 0.18f)) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.Lock, null, tint = GoldAccent, modifier = Modifier.size(11.dp))
                                                Text(watchAdLabel, color = GoldAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Card Back & Deck Skins (Dirty Seven & Okey)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Style, null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("Card & Tile Skin", "Kart & Taş Deseni", "Karten- & Stein-Skin", "Style Cartes & Tuiles", "Estilo de Cartas y Fichas", "牌背与棋牌皮肤"),
                            color = IvoryWhite,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        TableSkin.entries.forEach { skin ->
                            val unlocked = skin in unlockedSkins
                            val active = skin == selectedSkin
                            val skinName = when (skin) {
                                TableSkin.ROYAL_COBALT -> tr("Royal Cobalt", "Kraliyet Kobalt", "Königs-Kobalt", "Cobalt Royal", "Cobalto Real", "皇家钴蓝")
                                TableSkin.CRIMSON_VELVET -> tr("Crimson Velvet", "Yakut Kadife", "Karmesin-Samt", "Velours Cramoisi", "Terciopelo Carmesí", "绯红丝绒")
                                TableSkin.OBSIDIAN_GOLD -> tr("Obsidian Gold", "Obsidyen Altın", "Obsidian-Gold", "Obsidienne Or", "Obsidiana Oro", "黑曜流金")
                                TableSkin.EMERALD_ROYAL -> tr("Emerald Royal", "Zümrüt Kraliyet", "Smaragd-Royal", "Émeraude Royale", "Esmeralda Real", "皇家翡翠")
                            }
                            Surface(
                                onClick = {
                                    if (unlocked) {
                                        RewardStore.selectTableSkin(context, skin)
                                    } else if (activity != null) {
                                        AdManager.showRewardedAd(
                                            activity = activity,
                                            onRewardEarned = { _, _ ->
                                                RewardStore.unlockAndSelectTableSkin(context, skin)
                                            },
                                            onUnavailable = {
                                                Toast.makeText(context, offlineToast, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) Color(skin.gradientStartArgb).copy(alpha = 0.22f) else BgDeep.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) Color(skin.trimArgb).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 20.dp, height = 28.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color(skin.gradientStartArgb), Color(skin.gradientEndArgb))
                                                    )
                                                )
                                        )
                                        Text(
                                            text = skinName,
                                            color = IvoryWhite,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                    if (active) {
                                        Icon(Icons.Rounded.Check, null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                                    } else if (!unlocked) {
                                        Surface(shape = CircleShape, color = GoldAccent.copy(alpha = 0.18f)) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.Lock, null, tint = GoldAccent, modifier = Modifier.size(11.dp))
                                                Text(watchAdLabel, color = GoldAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (AdConfig.IS_USING_TEST_IDS) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = BgDeep.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "AdMob Test Lab (Test IDs)",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (activity != null && interstitialReady) {
                                            AdManager.showInterstitialNow(activity) {
                                                Toast.makeText(context, "Interstitial closed", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            AdManager.preloadInterstitial(context)
                                            Toast.makeText(
                                                context,
                                                "Loading test interstitial (needs internet)…",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (interstitialReady) TealBt.copy(alpha = 0.7f) else SlateMuted.copy(alpha = 0.4f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (interstitialReady) "Interstitial ✓" else "Interstitial …",
                                        color = if (interstitialReady) TealBt else SlateMuted,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (activity != null && rewardedReady) {
                                            AdManager.showRewardedAd(
                                                activity = activity,
                                                onRewardEarned = { amount, type ->
                                                    Toast.makeText(
                                                        context,
                                                        "Reward earned: +$amount $type",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                },
                                                onUnavailable = {
                                                    Toast.makeText(
                                                        context,
                                                        "Rewarded ad unavailable offline",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            )
                                        } else {
                                            AdManager.preloadRewarded(context)
                                            Toast.makeText(
                                                context,
                                                "Loading test rewarded ad (needs internet)…",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (rewardedReady) GoldAccent.copy(alpha = 0.7f) else SlateMuted.copy(alpha = 0.4f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (rewardedReady) "Rewarded ✓" else "Rewarded …",
                                        color = if (rewardedReady) GoldAccent else SlateMuted,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = BgDeep
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            en = "Done",
                            tr = "Tamam",
                            de = "Fertig",
                            fr = "Terminé",
                            es = "Listo",
                            zh = "完成"
                        ),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoGameCard(
    game: GameTile,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val title = game.localizedTitle(language)
    val tag = game.localizedTag(language)
    val players = game.localizedPlayers(language)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bentoScale"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, game.accent.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (game.wideSpan) Modifier.height(152.dp) else Modifier.aspectRatio(0.84f)
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(game.gradientStart, game.gradientEnd),
                        start = Offset(0f, 0f),
                        end = Offset(400f, 600f)
                    )
                )
        ) {
            // Soft corner spotlight
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(game.accent.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.8f, size.height * 0.2f),
                        radius = size.width * 0.7f
                    ),
                    center = Offset(size.width * 0.8f, size.height * 0.2f),
                    radius = size.width * 0.7f
                )
            }

            if (game.wideSpan) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.28f),
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = players,
                                    color = IvoryWhite.copy(alpha = 0.9f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (game.supportsBt) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        tint = game.accent,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = title,
                            color = IvoryWhite,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = tag,
                            color = IvoryWhite.copy(alpha = 0.65f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    SudokuHeroArt(modifier = Modifier.size(104.dp))

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(game.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = game.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top pill row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.28f),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = players,
                                color = IvoryWhite.copy(alpha = 0.9f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (game.supportsBt) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    tint = game.accent,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(game.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = game.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Center Hero Artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when (game.kind) {
                        GameKind.OKEY -> OkeyHeroArt(modifier = Modifier.size(96.dp))
                        GameKind.TAVLA -> TavlaHeroArt(modifier = Modifier.size(96.dp))
                        GameKind.DIRTY_SEVEN -> DirtySevenHeroArt(modifier = Modifier.size(96.dp))
                        GameKind.MINESWEEPER -> MinesweeperHeroArt(modifier = Modifier.size(96.dp))
                        GameKind.SUDOKU -> SudokuHeroArt(modifier = Modifier.size(96.dp))
                        GameKind.BATTLESHIP -> BattleshipHeroArt(modifier = Modifier.size(96.dp))
                    }
                }

                // Bottom clean title + 2-word tag
                Column {
                    Text(
                        text = title,
                        color = IvoryWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = tag,
                        color = IvoryWhite.copy(alpha = 0.62f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun OkeyHeroArt(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left tilted blue tile
        rotate(-11f, pivot = Offset(w * 0.36f, h * 0.55f)) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.14f, h * 0.18f),
                size = Size(w * 0.42f, h * 0.62f),
                cornerRadius = CornerRadius(20f, 20f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFFDF7), Color(0xFFE8DFC8))),
                topLeft = Offset(w * 0.12f, h * 0.15f),
                size = Size(w * 0.42f, h * 0.62f),
                cornerRadius = CornerRadius(20f, 20f)
            )
            val r1 = measurer.measure(
                "12",
                TextStyle(color = Color(0xFF0284C7), fontSize = 16.sp, fontWeight = FontWeight.Black)
            )
            drawText(r1, topLeft = Offset(w * 0.33f - r1.size.width / 2f, h * 0.24f))
            drawCircle(color = Color(0xFF0284C7).copy(alpha = 0.75f), radius = w * 0.038f, center = Offset(w * 0.33f, h * 0.58f))
        }

        // Front crimson tile
        rotate(7f, pivot = Offset(w * 0.62f, h * 0.55f)) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.4f),
                topLeft = Offset(w * 0.44f, h * 0.20f),
                size = Size(w * 0.44f, h * 0.64f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEDE4CE))),
                topLeft = Offset(w * 0.42f, h * 0.17f),
                size = Size(w * 0.44f, h * 0.64f),
                cornerRadius = CornerRadius(22f, 22f)
            )
            val r2 = measurer.measure(
                "13",
                TextStyle(color = Color(0xFFE11D48), fontSize = 18.sp, fontWeight = FontWeight.Black)
            )
            drawText(r2, topLeft = Offset(w * 0.64f - r2.size.width / 2f, h * 0.26f))
            drawCircle(color = Color(0xFFE11D48), radius = w * 0.042f, center = Offset(w * 0.64f, h * 0.61f))
        }
    }
}

@Composable
private fun TavlaHeroArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Circular ivory & obsidian checkers with specular sheen
        drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = w * 0.22f, center = Offset(w * 0.34f, h * 0.62f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFD6C7A9)),
                center = Offset(w * 0.28f, h * 0.54f),
                radius = w * 0.26f
            ),
            radius = w * 0.22f,
            center = Offset(w * 0.32f, h * 0.58f)
        )
        drawCircle(
            color = Color(0xFFB5A17E),
            radius = w * 0.13f,
            center = Offset(w * 0.32f, h * 0.58f),
            style = Stroke(width = 2.5f)
        )

        // Obsidian checker overlapping
        drawCircle(color = Color.Black.copy(alpha = 0.4f), radius = w * 0.20f, center = Offset(w * 0.66f, h * 0.70f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF475569), Color(0xFF0F172A)),
                center = Offset(w * 0.60f, h * 0.62f),
                radius = w * 0.24f
            ),
            radius = w * 0.20f,
            center = Offset(w * 0.64f, h * 0.66f)
        )
        drawCircle(
            color = Color(0xFF64748B).copy(alpha = 0.5f),
            radius = w * 0.11f,
            center = Offset(w * 0.64f, h * 0.66f),
            style = Stroke(width = 2f)
        )

        // Floating angled white die
        rotate(14f, pivot = Offset(w * 0.64f, h * 0.28f)) {
            val dieSize = w * 0.34f
            val left = w * 0.47f
            val top = h * 0.11f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(left + 3f, top + 5f),
                size = Size(dieSize, dieSize),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color.White, Color(0xFFE2E8F0))),
                topLeft = Offset(left, top),
                size = Size(dieSize, dieSize),
                cornerRadius = CornerRadius(18f, 18f)
            )
            val r = dieSize * 0.095f
            val pips = listOf(
                Offset(left + dieSize * 0.26f, top + dieSize * 0.26f),
                Offset(left + dieSize * 0.74f, top + dieSize * 0.26f),
                Offset(left + dieSize * 0.50f, top + dieSize * 0.50f),
                Offset(left + dieSize * 0.26f, top + dieSize * 0.74f),
                Offset(left + dieSize * 0.74f, top + dieSize * 0.74f)
            )
            pips.forEach { drawCircle(color = Color(0xFF0F172A), radius = r, center = it) }
        }
    }
}

@Composable
private fun DirtySevenHeroArt(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Back card
        rotate(-14f, pivot = Offset(w * 0.38f, h * 0.56f)) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF1E3A8A))),
                topLeft = Offset(w * 0.14f, h * 0.14f),
                size = Size(w * 0.46f, h * 0.66f),
                cornerRadius = CornerRadius(20f, 20f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.18f, h * 0.18f),
                size = Size(w * 0.38f, h * 0.58f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 2f)
            )
        }

        // Front 7 card
        rotate(9f, pivot = Offset(w * 0.60f, h * 0.54f)) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.4f),
                topLeft = Offset(w * 0.39f, h * 0.19f),
                size = Size(w * 0.48f, h * 0.68f),
                cornerRadius = CornerRadius(20f, 20f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9))),
                topLeft = Offset(w * 0.37f, h * 0.16f),
                size = Size(w * 0.48f, h * 0.68f),
                cornerRadius = CornerRadius(20f, 20f)
            )
            val rank = measurer.measure(
                "7",
                TextStyle(color = Color(0xFFE11D48), fontSize = 18.sp, fontWeight = FontWeight.Black)
            )
            drawText(rank, topLeft = Offset(w * 0.44f, h * 0.21f))
            val heart = measurer.measure(
                "♥",
                TextStyle(color = Color(0xFFE11D48), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            )
            drawText(heart, topLeft = Offset(w * 0.61f - heart.size.width / 2f, h * 0.44f))
        }
    }
}

@Composable
private fun MinesweeperHeroArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = w * 0.06f
        val cell = (w * 0.76f - gap) / 2f
        val startX = w * 0.12f
        val startY = h * 0.12f

        // 2x2 sleek modern rounded tiles
        val positions = listOf(
            Offset(startX, startY),
            Offset(startX + cell + gap, startY),
            Offset(startX, startY + cell + gap),
            Offset(startX + cell + gap, startY + cell + gap)
        )
        positions.forEachIndexed { idx, pos ->
            val bg = when (idx) {
                1 -> Color(0xFF14B8A6).copy(alpha = 0.28f)
                2 -> Color(0xFFF43F5E).copy(alpha = 0.24f)
                else -> Color(0xFF1E3A4C)
            }
            drawRoundRect(
                color = bg,
                topLeft = pos,
                size = Size(cell, cell),
                cornerRadius = CornerRadius(20f, 20f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = pos,
                size = Size(cell, cell),
                cornerRadius = CornerRadius(20f, 20f),
                style = Stroke(width = 2f)
            )
        }

        // Flag in top-right cell (index 1)
        val fPos = positions[1]
        val poleX = fPos.x + cell * 0.34f
        drawLine(
            color = IvoryWhite,
            start = Offset(poleX, fPos.y + cell * 0.22f),
            end = Offset(poleX, fPos.y + cell * 0.78f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        val flag = Path().apply {
            moveTo(poleX, fPos.y + cell * 0.22f)
            lineTo(fPos.x + cell * 0.78f, fPos.y + cell * 0.38f)
            lineTo(poleX, fPos.y + cell * 0.54f)
            close()
        }
        drawPath(flag, color = Color(0xFF2DD4BF))

        // Crisp naval mine in bottom-left cell (index 2)
        val mPos = positions[2]
        val mCenter = Offset(mPos.x + cell * 0.5f, mPos.y + cell * 0.5f)
        val r = cell * 0.22f
        for (i in 0 until 4) {
            val angle = i * (Math.PI / 4.0)
            val dx = (kotlin.math.cos(angle) * cell * 0.34f).toFloat()
            val dy = (kotlin.math.sin(angle) * cell * 0.34f).toFloat()
            drawLine(
                color = Color(0xFFFB7185),
                start = Offset(mCenter.x - dx, mCenter.y - dy),
                end = Offset(mCenter.x + dx, mCenter.y + dy),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = Color(0xFFF43F5E), radius = r, center = mCenter)
        drawCircle(color = Color.White.copy(alpha = 0.8f), radius = r * 0.28f, center = Offset(mCenter.x - r * 0.3f, mCenter.y - r * 0.3f))
    }
}

@Composable
private fun SudokuHeroArt(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.08f
        val gap = w * 0.045f
        val cell = (w - pad * 2 - gap * 2) / 3f

        val digits = listOf(
            "9" to Color(0xFFA78BFA),
            "" to Color.Transparent,
            "4" to IvoryWhite,
            "" to Color.Transparent,
            "5" to Color(0xFF38BDF8),
            "" to Color.Transparent,
            "2" to IvoryWhite,
            "" to Color.Transparent,
            "7" to Color(0xFFA78BFA)
        )

        for (r in 0..2) {
            for (c in 0..2) {
                val idx = r * 3 + c
                val x = pad + c * (cell + gap)
                val y = pad + r * (cell + gap)
                val (label, tint) = digits[idx]
                val highlighted = idx == 0 || idx == 4 || idx == 8

                drawRoundRect(
                    color = if (highlighted) tint.copy(alpha = 0.20f) else Color(0xFF1F163D),
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    color = if (highlighted) tint.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f),
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(12f, 12f),
                    style = Stroke(width = 1.8f)
                )
                if (label.isNotEmpty()) {
                    val res = measurer.measure(
                        label,
                        TextStyle(color = tint, fontSize = 13.sp, fontWeight = FontWeight.Black)
                    )
                    drawText(
                        res,
                        topLeft = Offset(
                            x + (cell - res.size.width) / 2f,
                            y + (cell - res.size.height) / 2f
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun BattleshipHeroArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val maxR = w * 0.42f

        // Sonar radar rings
        drawCircle(
            color = Color(0xFF22D3EE).copy(alpha = 0.14f),
            radius = maxR,
            center = center
        )
        drawCircle(
            color = Color(0xFF22D3EE).copy(alpha = 0.40f),
            radius = maxR,
            center = center,
            style = Stroke(width = 2f)
        )
        drawCircle(
            color = Color(0xFF22D3EE).copy(alpha = 0.25f),
            radius = maxR * 0.62f,
            center = center,
            style = Stroke(width = 1.5f)
        )
        // Crosshair axes
        drawLine(
            color = Color(0xFF22D3EE).copy(alpha = 0.22f),
            start = Offset(center.x - maxR, center.y),
            end = Offset(center.x + maxR, center.y),
            strokeWidth = 1.5f
        )
        drawLine(
            color = Color(0xFF22D3EE).copy(alpha = 0.22f),
            start = Offset(center.x, center.y - maxR),
            end = Offset(center.x, center.y + maxR),
            strokeWidth = 1.5f
        )

        // Sleek angled battleship hull silhouette
        rotate(-28f, pivot = center) {
            val shipPath = Path().apply {
                moveTo(w * 0.20f, h * 0.50f)
                lineTo(w * 0.30f, h * 0.41f)
                lineTo(w * 0.72f, h * 0.41f)
                lineTo(w * 0.83f, h * 0.50f)
                lineTo(w * 0.72f, h * 0.59f)
                lineTo(w * 0.30f, h * 0.59f)
                close()
            }
            drawPath(shipPath, color = Color(0xFF94A3B8))
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(w * 0.40f, h * 0.45f),
                size = Size(w * 0.22f, h * 0.10f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }

        // Red target lock blip
        drawCircle(color = Color(0xFFF43F5E).copy(alpha = 0.32f), radius = w * 0.10f, center = Offset(w * 0.63f, h * 0.38f))
        drawCircle(color = Color(0xFFF43F5E), radius = w * 0.048f, center = Offset(w * 0.63f, h * 0.38f))
    }
}

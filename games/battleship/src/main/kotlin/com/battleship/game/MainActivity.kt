package com.battleship.game

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airplanemodegames.ads.AdManager
import com.airplanemodegames.i18n.LanguageManager
import com.battleship.game.bluetooth.BluetoothTransportManager
import com.battleship.game.ui.BattleshipSessionViewModel
import com.battleship.game.ui.NavalScreenRoute
import com.battleship.game.ui.screens.BattleshipHomeScreen
import com.battleship.game.ui.screens.BattleshipHostLobbyScreen
import com.battleship.game.ui.screens.BattleshipJoinLobbyScreen
import com.battleship.game.ui.screens.BattleshipMatchScreen
import com.battleship.game.ui.screens.BattleshipRulesDialog

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.init(this)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF22D3EE),
                    background = Color(0xFF040A12),
                    surface = Color(0xFF10263F),
                    onBackground = Color(0xFFF8FAFC),
                    onSurface = Color(0xFFF8FAFC)
                )
            ) {
                BattleshipApp()
            }
        }
    }
}

@Composable
fun BattleshipApp(
    sessionViewModel: BattleshipSessionViewModel = viewModel()
) {
    val state by sessionViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val activity = LocalContext.current as? android.app.Activity

    var hasPermissions by remember {
        mutableStateOf(sessionViewModel.transport.hasAllRequiredPermissions())
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermissions = sessionViewModel.transport.hasAllRequiredPermissions()
        sessionViewModel.onPermissionsResult()
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        sessionViewModel.onPermissionsResult()
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        sessionViewModel.onPermissionsResult()
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        sessionViewModel.dismissToast()
    }

    BackHandler(enabled = state.screen != NavalScreenRoute.HOME) {
        sessionViewModel.leaveToHome()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding() * 0f)
        ) {
            when (state.screen) {
                NavalScreenRoute.HOME -> BattleshipHomeScreen(
                    state = state,
                    hasPermissions = hasPermissions,
                    onPlayerNameChange = sessionViewModel::updatePlayerName,
                    onPresetChange = sessionViewModel::updatePreset,
                    onRequestPermissions = {
                        permissionLauncher.launch(
                            BluetoothTransportManager.requiredPermissions().toTypedArray()
                        )
                    },
                    onEnableBluetooth = {
                        runCatching {
                            enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        }
                    },
                    onStartSolo = sessionViewModel::startSoloMatch,
                    onHostBluetooth = sessionViewModel::openHostLobby,
                    onJoinBluetooth = sessionViewModel::openJoinLobby,
                    onStartPassAndPlay = sessionViewModel::startPassAndPlayMatch,
                    onOpenRules = { sessionViewModel.toggleRulesSheet(true) }
                )

                NavalScreenRoute.HOST_LOBBY -> BattleshipHostLobbyScreen(
                    state = state,
                    onPresetChange = sessionViewModel::updatePreset,
                    onMakeDiscoverable = {
                        runCatching {
                            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                            }
                            discoverableLauncher.launch(intent)
                        }
                    },
                    onStartMatch = sessionViewModel::startHostedBluetoothMatch,
                    onCancel = sessionViewModel::leaveToHome
                )

                NavalScreenRoute.JOIN_LOBBY -> BattleshipJoinLobbyScreen(
                    state = state,
                    onRescan = sessionViewModel::rescanNearbyPhones,
                    onSelectHost = sessionViewModel::connectToHostDevice,
                    onCancel = sessionViewModel::leaveToHome
                )

                NavalScreenRoute.NAVAL_MATCH -> {
                    val view = state.gameView
                    if (view != null) {
                        BattleshipMatchScreen(
                            state = state,
                            view = view,
                            onSetupCellTap = sessionViewModel::onSetupGridTap,
                            onSelectShip = sessionViewModel::selectDraftShip,
                            onShuffleFleet = sessionViewModel::shuffleDraftFleet,
                            onRotateShip = sessionViewModel::rotateSelectedShip,
                            onLockFleet = sessionViewModel::lockInFleet,
                            onRadarShotTap = sessionViewModel::onEnemyRadarTapped,
                            onRevealCurtain = sessionViewModel::revealPassAndPlayCurtain,
                            onRematch = {
                                AdManager.onMatchCompleted(activity) {
                                    sessionViewModel.playAgainRematch()
                                }
                            },
                            onOpenRules = { sessionViewModel.toggleRulesSheet(true) },
                            onLeaveMatch = sessionViewModel::leaveToHome
                        )
                    }
                }
            }

            if (state.showRulesSheet) {
                BattleshipRulesDialog(onDismiss = { sessionViewModel.toggleRulesSheet(false) })
            }
        }
    }
}

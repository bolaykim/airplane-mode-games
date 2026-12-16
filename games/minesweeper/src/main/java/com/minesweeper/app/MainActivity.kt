package com.minesweeper.app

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airplanemodegames.ads.AdManager
import com.airplanemodegames.i18n.LanguageManager
import com.minesweeper.app.bluetooth.BluetoothTransportManager
import com.minesweeper.app.duel.MineHunterSessionViewModel
import com.minesweeper.app.duel.MinesweeperScreenRoute
import com.minesweeper.app.ui.MineHunterScreen
import com.minesweeper.app.ui.MinesweeperHomeScreen
import com.minesweeper.app.ui.MinesweeperHostLobbyScreen
import com.minesweeper.app.ui.MinesweeperJoinLobbyScreen
import com.minesweeper.app.ui.MinesweeperRulesDialog
import com.minesweeper.app.ui.MinesweeperScreen
import com.minesweeper.app.ui.theme.MinesweeperTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.init(this)
        enableEdgeToEdge()
        setContent {
            MinesweeperTheme(darkTheme = true) {
                MinesweeperApp()
            }
        }
    }
}

@Composable
fun MinesweeperApp(
    sessionViewModel: MineHunterSessionViewModel = viewModel()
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

    BackHandler(enabled = state.screen != MinesweeperScreenRoute.HOME) {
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
                MinesweeperScreenRoute.HOME -> MinesweeperHomeScreen(
                    state = state,
                    hasPermissions = hasPermissions,
                    onPlayerNameChange = sessionViewModel::updatePlayerName,
                    onBoardSizeChange = sessionViewModel::updateBoardSize,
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
                    onStartSolo = sessionViewModel::startSoloMode,
                    onHostBluetoothDuel = sessionViewModel::openHostLobby,
                    onJoinBluetoothDuel = sessionViewModel::openJoinLobby,
                    onStartPassAndPlayDuel = sessionViewModel::startPassAndPlayDuel,
                    onOpenRules = { sessionViewModel.toggleRulesSheet(true) }
                )

                MinesweeperScreenRoute.SOLO_GAME -> MinesweeperScreen(
                    initialPreset = state.soloPreset,
                    onBack = sessionViewModel::leaveToHome
                )

                MinesweeperScreenRoute.HOST_LOBBY -> MinesweeperHostLobbyScreen(
                    state = state,
                    onBoardSizeChange = sessionViewModel::updateBoardSize,
                    onMakeDiscoverable = {
                        runCatching {
                            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                            }
                            discoverableLauncher.launch(intent)
                        }
                    },
                    onStartDuel = sessionViewModel::startHostedDuelMatch,
                    onCancel = sessionViewModel::leaveToHome
                )

                MinesweeperScreenRoute.JOIN_LOBBY -> MinesweeperJoinLobbyScreen(
                    state = state,
                    onRescan = sessionViewModel::rescanNearbyPhones,
                    onSelectHost = sessionViewModel::connectToHostDevice,
                    onCancel = sessionViewModel::leaveToHome
                )

                MinesweeperScreenRoute.DUEL_GAME -> {
                    val view = state.duelView
                    if (view != null) {
                        MineHunterScreen(
                            view = view,
                            role = state.role,
                            onCellTap = sessionViewModel::onDuelCellTapped,
                            onRematch = {
                                AdManager.onMatchCompleted(activity) {
                                    sessionViewModel.playAgainDuelRematch()
                                }
                            },
                            onOpenRules = { sessionViewModel.toggleRulesSheet(true) },
                            onLeaveDuel = sessionViewModel::leaveToHome
                        )
                    }
                }
            }

            if (state.showRulesSheet) {
                MinesweeperRulesDialog(onDismiss = { sessionViewModel.toggleRulesSheet(false) })
            }
        }
    }
}

package com.tavla.game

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
import com.tavla.game.bluetooth.BluetoothTransportManager
import com.tavla.game.ui.AppScreen
import com.tavla.game.ui.GameSessionViewModel
import com.tavla.game.ui.screens.GameBoardScreen
import com.tavla.game.ui.screens.HomeScreen
import com.tavla.game.ui.screens.HostLobbyScreen
import com.tavla.game.ui.screens.JoinLobbyScreen
import com.tavla.game.ui.screens.RulesDialog
import com.tavla.game.ui.theme.TavlaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.init(this)
        enableEdgeToEdge()
        setContent {
            TavlaTheme {
                TavlaApp()
            }
        }
    }
}

@Composable
fun TavlaApp(
    sessionViewModel: GameSessionViewModel = viewModel()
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

    BackHandler(enabled = state.screen != AppScreen.HOME) {
        sessionViewModel.leaveBoardAndReturnHome()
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
                AppScreen.HOME -> HomeScreen(
                    state = state,
                    hasPermissions = hasPermissions,
                    onPlayerNameChange = sessionViewModel::updatePlayerName,
                    onTargetScoreChange = sessionViewModel::updateTargetMatchScore,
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
                    onHostBluetoothBoard = sessionViewModel::openHostLobby,
                    onJoinBluetoothBoard = sessionViewModel::openJoinLobby,
                    onStartSoloMatch = sessionViewModel::startSoloQuickMatch,
                    onStartPassAndPlay = sessionViewModel::startPassAndPlayMatch,
                    onOpenRules = { sessionViewModel.toggleRulesSheet(true) }
                )

                AppScreen.HOST_LOBBY -> HostLobbyScreen(
                    state = state,
                    onTargetScoreChange = sessionViewModel::updateTargetMatchScore,
                    onMakeDiscoverable = {
                        runCatching {
                            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                            }
                            discoverableLauncher.launch(intent)
                        }
                    },
                    onStartMatch = sessionViewModel::startHostedMatch,
                    onCancel = sessionViewModel::leaveBoardAndReturnHome
                )

                AppScreen.JOIN_LOBBY -> JoinLobbyScreen(
                    state = state,
                    onRescan = sessionViewModel::rescanNearbyPhones,
                    onSelectHost = sessionViewModel::connectToHostDevice,
                    onCancel = sessionViewModel::leaveBoardAndReturnHome
                )

                AppScreen.GAME_BOARD -> {
                    val view = state.gameView
                    if (view != null) {
                        GameBoardScreen(
                            view = view,
                            role = state.role,
                            selectedPoint = state.selectedPoint,
                            onLocationTap = sessionViewModel::onBoardLocationTapped,
                            onRollDice = sessionViewModel::onRollDiceTapped,
                            onQuickMove = sessionViewModel::onQuickMoveTapped,
                            onUndoStep = sessionViewModel::onUndoStepTapped,
                            onPassBlockedTurn = sessionViewModel::onPassBlockedTurnTapped,
                            onStartNextRound = sessionViewModel::startNextRound,
                            onPlayAgainNewMatch = {
                                AdManager.onMatchCompleted(activity) {
                                    sessionViewModel.playAgainNewMatch()
                                }
                            },
                            onShowRules = { sessionViewModel.toggleRulesSheet(true) },
                            onLeaveBoard = sessionViewModel::leaveBoardAndReturnHome
                        )
                    }
                }
            }

            if (state.showRulesSheet) {
                RulesDialog(onDismiss = { sessionViewModel.toggleRulesSheet(false) })
            }
        }
    }
}

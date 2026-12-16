package com.sudoku.game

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
import com.sudoku.game.bluetooth.BluetoothTransportManager
import com.sudoku.game.ui.SudokuScreenRoute
import com.sudoku.game.ui.SudokuSessionViewModel
import com.sudoku.game.ui.screens.SoloSudokuScreen
import com.sudoku.game.ui.screens.SudokuDuelScreen
import com.sudoku.game.ui.screens.SudokuHomeScreen
import com.sudoku.game.ui.screens.SudokuHostLobbyScreen
import com.sudoku.game.ui.screens.SudokuJoinLobbyScreen
import com.sudoku.game.ui.screens.SudokuRulesDialog

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.init(this)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFA78BFA),
                    background = Color(0xFF080614),
                    surface = Color(0xFF1E1740),
                    onBackground = Color(0xFFF8FAFC),
                    onSurface = Color(0xFFF8FAFC)
                )
            ) {
                SudokuApp()
            }
        }
    }
}

@Composable
fun SudokuApp(
    sessionViewModel: SudokuSessionViewModel = viewModel()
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

    BackHandler(enabled = state.screen != SudokuScreenRoute.HOME) {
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
                SudokuScreenRoute.HOME -> SudokuHomeScreen(
                    state = state,
                    hasPermissions = hasPermissions,
                    onPlayerNameChange = sessionViewModel::updatePlayerName,
                    onDifficultyChange = sessionViewModel::updateDifficulty,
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
                    onStartSolo = { sessionViewModel.startSoloMatch() },
                    onHostBluetoothDuel = sessionViewModel::openHostLobby,
                    onJoinBluetoothDuel = sessionViewModel::openJoinLobby,
                    onStartPassAndPlayDuel = sessionViewModel::startPassAndPlayDuel,
                    onOpenRules = { sessionViewModel.toggleRulesSheet(true) }
                )

                SudokuScreenRoute.SOLO_GAME -> {
                    val solo = state.soloState
                    if (solo != null) {
                        SoloSudokuScreen(
                            state = solo,
                            onCellTap = sessionViewModel::onSoloCellTap,
                            onDigitTap = sessionViewModel::onSoloDigitInput,
                            onToggleNotes = sessionViewModel::onSoloToggleNotes,
                            onErase = sessionViewModel::onSoloErase,
                            onUndo = sessionViewModel::onSoloUndo,
                            onHint = sessionViewModel::onSoloHint,
                            onAddRewardedHints = { sessionViewModel.addSoloHints(3) },
                            onSelectDifficulty = sessionViewModel::startSoloMatch,
                            onOpenRules = { sessionViewModel.toggleRulesSheet(true) },
                            onBack = sessionViewModel::leaveToHome
                        )
                    }
                }

                SudokuScreenRoute.HOST_LOBBY -> SudokuHostLobbyScreen(
                    state = state,
                    onDifficultyChange = sessionViewModel::updateDifficulty,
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

                SudokuScreenRoute.JOIN_LOBBY -> SudokuJoinLobbyScreen(
                    state = state,
                    onRescan = sessionViewModel::rescanNearbyPhones,
                    onSelectHost = sessionViewModel::connectToHostDevice,
                    onCancel = sessionViewModel::leaveToHome
                )

                SudokuScreenRoute.DUEL_GAME -> {
                    val view = state.duelView
                    if (view != null) {
                        SudokuDuelScreen(
                            view = view,
                            role = state.role,
                            selectedRow = state.duelSelectedRow,
                            selectedCol = state.duelSelectedCol,
                            onSelectCell = sessionViewModel::onDuelCellSelect,
                            onDigitTap = sessionViewModel::onDuelDigitInput,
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
                SudokuRulesDialog(onDismiss = { sessionViewModel.toggleRulesSheet(false) })
            }
        }
    }
}

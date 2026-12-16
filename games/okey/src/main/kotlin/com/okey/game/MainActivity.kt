package com.okey.game

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airplanemodegames.ads.AdManager
import com.airplanemodegames.i18n.LanguageManager
import com.okey.game.bluetooth.BluetoothTransportManager
import com.okey.game.ui.AppScreen
import com.okey.game.ui.GameSessionViewModel
import com.okey.game.ui.SessionRole
import com.okey.game.ui.screens.GameBoardScreen
import com.okey.game.ui.screens.HomeScreen
import com.okey.game.ui.screens.HostLobbyScreen
import com.okey.game.ui.screens.JoinLobbyScreen
import com.okey.game.ui.screens.RulesDialog
import com.okey.game.ui.theme.BrassGold
import com.okey.game.ui.theme.CabinWoodContainer
import com.okey.game.ui.theme.OkeyTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: GameSessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.init(this)
        enableEdgeToEdge()

        setContent {
            OkeyTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                var hasPermissions by remember {
                    mutableStateOf(viewModel.transport.hasAllRequiredPermissions())
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    hasPermissions = viewModel.transport.hasAllRequiredPermissions()
                    viewModel.onPermissionsResult()
                }

                val enableBluetoothLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    viewModel.transport.refreshBluetoothState()
                }

                val discoverableLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    // Host is now discoverable for 120s
                }

                val requestPermissions = {
                    permissionLauncher.launch(BluetoothTransportManager.requiredPermissions().toTypedArray())
                }
                val requestEnableBluetooth = {
                    enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                }
                val requestDiscoverable = {
                    val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                        putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
                    }
                    discoverableLauncher.launch(intent)
                }

                BackHandler(enabled = state.screen != AppScreen.HOME) {
                    viewModel.leaveToHome()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.screen) {
                        AppScreen.HOME -> {
                            HomeScreen(
                                state = state,
                                hasPermissions = hasPermissions,
                                onPlayerNameChange = viewModel::updatePlayerName,
                                onTargetScoreChange = viewModel::updateTargetStartingScore,
                                onPassAndPlayCountChange = viewModel::updatePassAndPlayCount,
                                onRequestPermissions = requestPermissions,
                                onEnableBluetooth = requestEnableBluetooth,
                                onHostBluetoothTable = viewModel::openHostLobby,
                                onJoinBluetoothTable = viewModel::openJoinLobby,
                                onStartSoloMatch = viewModel::startSoloMatch,
                                onStartPassAndPlay = viewModel::startPassAndPlayMatch,
                                onOpenRules = { viewModel.toggleRulesSheet(true) }
                            )
                        }

                        AppScreen.HOST_LOBBY -> {
                            HostLobbyScreen(
                                state = state,
                                isHost = state.role == SessionRole.BLUETOOTH_HOST,
                                onMakeDiscoverable = requestDiscoverable,
                                onStartMatch = viewModel::startHostBluetoothMatch,
                                onLeave = viewModel::leaveToHome
                            )
                        }

                        AppScreen.JOIN_LOBBY -> {
                            JoinLobbyScreen(
                                state = state,
                                onRescan = viewModel::startBluetoothScan,
                                onSelectDevice = viewModel::connectToHostDevice,
                                onBack = viewModel::leaveToHome
                            )
                        }

                        AppScreen.GAME_BOARD -> {
                            val view = state.gameView
                            if (view != null) {
                                GameBoardScreen(
                                    state = state,
                                    view = view,
                                    onRackSlotTap = viewModel::onRackSlotTapped,
                                    onDrawFromPile = viewModel::onDrawFromPile,
                                    onDrawFromLeftDiscard = viewModel::onDrawFromLeftDiscard,
                                    onDiscardSelected = viewModel::onDiscardSelected,
                                    onFinishRound = viewModel::onFinishWithSelectedOrAuto,
                                    onClaimGosterge = viewModel::onClaimGosterge,
                                    onAutoArrange = viewModel::onAutoArrange,
                                    onRevealPassAndPlay = viewModel::revealPassAndPlaySeat,
                                    onNextRoundOrMatch = {
                                        AdManager.onMatchCompleted(this@MainActivity) {
                                            viewModel.startNextRoundOrMatch()
                                        }
                                    },
                                    onReturnToLobby = viewModel::returnToLobbyFromMatch,
                                    onOpenRules = { viewModel.toggleRulesSheet(true) }
                                )
                            }
                        }
                    }

                    if (state.showRulesSheet) {
                        RulesDialog(onDismiss = { viewModel.toggleRulesSheet(false) })
                    }

                    val toast = state.toastMessage
                    if (toast != null) {
                        LaunchedEffect(toast) {
                            delay(3200L)
                            viewModel.dismissToast()
                        }
                        Snackbar(
                            containerColor = CabinWoodContainer,
                            contentColor = BrassGold,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                        ) {
                            Text(text = toast)
                        }
                    }
                }
            }
        }
    }
}

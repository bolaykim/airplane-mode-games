package com.minesweeper.app.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MinesweeperViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        MinesweeperEngine.createNewGame(GameConfig.fromPreset(DifficultyPreset.BEGINNER))
    )
    val uiState: StateFlow<GameState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun onCellTap(row: Int, col: Int) {
        val previousStatus = _uiState.value.status
        _uiState.update { state ->
            if (state.flagMode) {
                MinesweeperEngine.toggleFlag(state, row, col)
            } else {
                MinesweeperEngine.revealCell(state, row, col)
            }
        }
        syncTimer(previousStatus, _uiState.value.status)
    }

    fun onCellLongPress(row: Int, col: Int) {
        _uiState.update { state ->
            MinesweeperEngine.toggleFlag(state, row, col)
        }
    }

    fun setFlagMode(enabled: Boolean) {
        _uiState.update { it.copy(flagMode = enabled) }
    }

    fun restartGame() {
        stopTimer()
        _uiState.update { state ->
            MinesweeperEngine.createNewGame(
                config = state.config,
                flagMode = false,
            )
        }
    }

    fun useSecondChance() {
        val current = _uiState.value
        if (current.status != GameStatus.LOST || current.secondChanceUsed) return
        _uiState.update { state -> MinesweeperEngine.reviveFromLoss(state) }
        if (_uiState.value.status == GameStatus.PLAYING) {
            startTimer()
        }
    }

    fun selectPreset(preset: DifficultyPreset) {
        if (preset == DifficultyPreset.CUSTOM) return
        stopTimer()
        _uiState.value = MinesweeperEngine.createNewGame(GameConfig.fromPreset(preset))
    }

    fun startCustomGame(rows: Int, cols: Int, mines: Int) {
        stopTimer()
        val config = GameConfig.custom(rows = rows, cols = cols, mines = mines)
        _uiState.value = MinesweeperEngine.createNewGame(config)
    }

    private fun syncTimer(previous: GameStatus, current: GameStatus) {
        if (previous != GameStatus.PLAYING && current == GameStatus.PLAYING) {
            startTimer()
        } else if (current != GameStatus.PLAYING) {
            stopTimer()
        }
    }

    private fun startTimer() {
        stopTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                _uiState.update { state ->
                    if (state.status == GameStatus.PLAYING) {
                        state.copy(elapsedSeconds = (state.elapsedSeconds + 1).coerceAtMost(9999))
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }
}

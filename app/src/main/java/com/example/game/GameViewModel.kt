package com.example.game

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences(GameConstants.PREFS_NAME, Context.MODE_PRIVATE)
    private val soundManager = EngineSoundManager()

    val engine = GameEngine(
        onSoundEvent = { event -> soundManager.playEvent(event) }
    )

    private val initialBest = prefs.getInt(GameConstants.KEY_BEST_SCORE, 0)
    private val initialSound = prefs.getBoolean(GameConstants.KEY_SOUND_ENABLED, true)

    private val _uiState = MutableStateFlow(
        GameUiState(
            phase = GamePhase.READY,
            bestScore = initialBest,
            soundEnabled = initialSound
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    // Incremented every rendered frame so Canvas redraws smoothly without recomposing overlays
    var frameTick by mutableLongStateOf(0L)
        private set

    init {
        soundManager.setMuted(!initialSound)
    }

    fun onAppResumed() {
        soundManager.startAudioLoop()
        soundManager.updateTelemetry(
            engineRunning = engine.phase == GamePhase.PLAYING,
            speedNorm = engine.speedNormalized,
            revBoost = engine.revBoost
        )
    }

    fun onAppPaused() {
        if (engine.phase == GamePhase.PLAYING) {
            engine.setPaused(true)
            syncUiState()
        }
        soundManager.pauseAudioLoop()
    }

    fun startRace() {
        soundManager.startAudioLoop()
        _uiState.update { it.copy(isNewBest = false) }
        engine.startNewRace()
        soundManager.updateTelemetry(true, engine.speedNormalized, engine.revBoost)
        syncUiState()
    }

    fun togglePause() {
        val nextPaused = engine.phase == GamePhase.PLAYING
        engine.setPaused(nextPaused)
        soundManager.updateTelemetry(
            engineRunning = engine.phase == GamePhase.PLAYING,
            speedNorm = engine.speedNormalized,
            revBoost = engine.revBoost
        )
        syncUiState()
    }

    fun returnToTitle() {
        engine.returnToTitle()
        soundManager.updateTelemetry(false, 0f, 0f)
        syncUiState()
    }

    fun toggleSound() {
        val newEnabled = !_uiState.value.soundEnabled
        soundManager.setMuted(!newEnabled)
        prefs.edit().putBoolean(GameConstants.KEY_SOUND_ENABLED, newEnabled).apply()
        _uiState.update { it.copy(soundEnabled = newEnabled) }
    }

    fun swipeLeft() {
        engine.swipeLeft()
    }

    fun swipeRight() {
        engine.swipeRight()
    }

    fun onFrame(dtSeconds: Float) {
        val previousPhase = engine.phase
        val previousScore = engine.score
        val previousCoins = engine.coinsCollected
        val previousKmh = engine.speedKmh
        val previousNearMisses = engine.nearMisses

        engine.update(dtSeconds)
        frameTick++

        soundManager.updateTelemetry(
            engineRunning = engine.phase == GamePhase.PLAYING,
            speedNorm = engine.speedNormalized,
            revBoost = engine.revBoost
        )

        if (engine.phase == GamePhase.GAME_OVER && previousPhase != GamePhase.GAME_OVER) {
            val currentBest = _uiState.value.bestScore
            val finalScore = engine.score
            val isNewBest = finalScore > currentBest
            val savedBest = if (isNewBest) {
                prefs.edit().putInt(GameConstants.KEY_BEST_SCORE, finalScore).apply()
                finalScore
            } else {
                currentBest
            }
            _uiState.update {
                it.copy(
                    phase = GamePhase.GAME_OVER,
                    score = finalScore,
                    bestScore = savedBest,
                    isNewBest = isNewBest,
                    coins = engine.coinsCollected,
                    speedKmh = engine.speedKmh,
                    topSpeedKmh = engine.topSpeedKmh,
                    nearMisses = engine.nearMisses,
                    speedTier = engine.speedTier
                )
            }
            return
        }

        if (previousPhase != engine.phase ||
            previousScore != engine.score ||
            previousCoins != engine.coinsCollected ||
            previousKmh != engine.speedKmh ||
            previousNearMisses != engine.nearMisses
        ) {
            syncUiState()
        }
    }

    private fun syncUiState() {
        _uiState.update {
            it.copy(
                phase = engine.phase,
                score = engine.score,
                coins = engine.coinsCollected,
                speedKmh = engine.speedKmh,
                topSpeedKmh = engine.topSpeedKmh,
                nearMisses = engine.nearMisses,
                speedTier = engine.speedTier
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }
}

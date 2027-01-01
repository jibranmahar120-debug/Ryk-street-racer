package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.ui.theme.CrispCream
import com.example.ui.theme.NightSurface

@Composable
fun RacerGameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val swipeThresholdPx = with(LocalDensity.current) { 24.dp.toPx() }

    // Manage AudioTrack & auto-pause cleanly with Android lifecycle
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResumed()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.onAppPaused()
    }

    // Back button behavior during gameplay / overlays
    BackHandler(enabled = uiState.phase != GamePhase.READY) {
        when (uiState.phase) {
            GamePhase.PLAYING -> viewModel.togglePause()
            GamePhase.PAUSED -> viewModel.returnToTitle()
            GamePhase.GAME_OVER -> viewModel.returnToTitle()
            else -> {}
        }
    }

    // Dedicated high-precision game loop locked to device display refresh rate
    LaunchedEffect(viewModel) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                lastNanos = frameNanos
                viewModel.onFrame(dt)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Live 3-lane highway Canvas with instant swipe & side-tap steering
        RoadCanvas(
            engine = viewModel.engine,
            frameTick = viewModel.frameTick,
            roadContentDescription = stringResource(R.string.cd_game_road),
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(uiState.phase, swipeThresholdPx) {
                    if (uiState.phase != GamePhase.PLAYING) return@pointerInput
                    var dragAccum = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onDragCancel = { dragAccum = 0f },
                        onDragEnd = { dragAccum = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragAccum += dragAmount
                            if (dragAccum <= -swipeThresholdPx) {
                                viewModel.swipeLeft()
                                dragAccum = 0f
                            } else if (dragAccum >= swipeThresholdPx) {
                                viewModel.swipeRight()
                                dragAccum = 0f
                            }
                        }
                    )
                }
                .pointerInput(uiState.phase) {
                    if (uiState.phase != GamePhase.PLAYING) return@pointerInput
                    detectTapGestures { offset ->
                        if (offset.x < size.width / 2f) {
                            viewModel.swipeLeft()
                        } else {
                            viewModel.swipeRight()
                        }
                    }
                }
        )

        // Start screen overlay with vibrant key art
        if (uiState.phase == GamePhase.READY) {
            StartOverlay(
                bestScore = uiState.bestScore,
                soundEnabled = uiState.soundEnabled,
                onStartClick = viewModel::startRace,
                onToggleSound = viewModel::toggleSound
            )
        }

        // In-game floating HUD & subtle bottom steer buttons
        if (uiState.phase == GamePhase.PLAYING ||
            uiState.phase == GamePhase.PAUSED ||
            uiState.phase == GamePhase.CRASHING
        ) {
            GameHud(
                uiState = uiState,
                onToggleSound = viewModel::toggleSound,
                onPauseClick = viewModel::togglePause,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        if (uiState.phase == GamePhase.PLAYING) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SteerChevronButton(
                    isLeft = true,
                    onClick = viewModel::swipeLeft,
                    contentDescription = stringResource(R.string.cd_steer_left),
                    testTag = "steer_left_button"
                )
                SteerChevronButton(
                    isLeft = false,
                    onClick = viewModel::swipeRight,
                    contentDescription = stringResource(R.string.cd_steer_right),
                    testTag = "steer_right_button"
                )
            }
        }

        if (uiState.phase == GamePhase.PAUSED) {
            PauseOverlay(
                onResume = viewModel::togglePause,
                onRestart = viewModel::startRace,
                onHome = viewModel::returnToTitle
            )
        }

        GameOverOverlay(
            visible = uiState.phase == GamePhase.GAME_OVER,
            uiState = uiState,
            onRestart = viewModel::startRace,
            onHome = viewModel::returnToTitle
        )
    }
}

@Composable
private fun SteerChevronButton(
    isLeft: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(NightSurface.copy(alpha = 0.56f))
            .border(1.5.dp, CrispCream.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = if (isLeft) {
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                } else {
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                },
                contentDescription = contentDescription,
                tint = CrispCream.copy(alpha = 0.9f),
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

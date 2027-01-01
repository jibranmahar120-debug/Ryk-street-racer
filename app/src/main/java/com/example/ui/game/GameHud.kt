package com.example.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameUiState
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrispCream
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightPlum
import com.example.ui.theme.NightSurface
import com.example.ui.theme.RacerRed
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.TurboTeal

@Composable
fun GameHud(
    uiState: GameUiState,
    onToggleSound: () -> Unit,
    onPauseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speedAccent = when {
        uiState.speedKmh >= 210 -> RacerRed
        uiState.speedKmh >= 155 -> SunsetOrange
        else -> TurboTeal
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Score & Coins Capsule
            Surface(
                color = NightSurface.copy(alpha = 0.86f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, CrispCream.copy(alpha = 0.20f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.label_score),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedLavender
                        )
                        Text(
                            text = uiState.score.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 20.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = CrispCream,
                            maxLines = 1,
                            modifier = Modifier.testTag("hud_score")
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 1.dp, height = 26.dp)
                            .background(CrispCream.copy(alpha = 0.16f))
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = stringResource(R.string.label_coins),
                            tint = CoinGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = uiState.coins.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 17.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = CoinGold,
                            maxLines = 1,
                            modifier = Modifier.testTag("hud_coins")
                        )
                    }
                }
            }

            // Right: Speed badge + Sound & Pause buttons (48dp touch targets)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = NightPlum.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, speedAccent.copy(alpha = 0.78f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = speedAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${uiState.speedKmh}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 16.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = speedAccent,
                            maxLines = 1,
                            modifier = Modifier.testTag("hud_speed")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NightSurface.copy(alpha = 0.84f))
                        .border(1.2.dp, CrispCream.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = stringResource(
                                if (uiState.soundEnabled) R.string.action_sound_on else R.string.action_sound_off
                            ),
                            tint = if (uiState.soundEnabled) TurboTeal else MutedLavender,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NightSurface.copy(alpha = 0.84f))
                        .border(1.2.dp, CrispCream.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onPauseClick,
                        modifier = Modifier.testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.action_pause),
                            tint = CrispCream,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

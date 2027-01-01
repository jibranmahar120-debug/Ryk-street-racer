package com.example.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameUiState
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldDeep
import com.example.ui.theme.CrispCream
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightPlum
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceHigh
import com.example.ui.theme.RacerRed
import com.example.ui.theme.RacerRedDeep
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.TurboTeal

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NightPlum.copy(alpha = 0.68f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = NightSurface,
            border = BorderStroke(2.dp, TurboTeal.copy(alpha = 0.65f)),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                    color = CrispCream
                )

                ArcadePrimaryButton(
                    text = stringResource(R.string.action_resume),
                    icon = Icons.Rounded.PlayArrow,
                    brush = Brush.horizontalGradient(listOf(TurboTeal, Color(0xFF00A8B5))),
                    onClick = onResume,
                    testTag = "resume_button"
                )

                ArcadePrimaryButton(
                    text = stringResource(R.string.action_restart),
                    icon = Icons.Rounded.Refresh,
                    brush = Brush.horizontalGradient(listOf(RacerRedDeep, RacerRed, SunsetOrange)),
                    onClick = onRestart,
                    testTag = "pause_restart_button"
                )

                OutlinedButton(
                    onClick = onHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_home_button"),
                    shape = RoundedCornerShape(25.dp),
                    border = BorderStroke(1.5.dp, CrispCream.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispCream)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_home),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    visible: Boolean,
    uiState: GameUiState,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(
            initialScale = 0.84f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NightPlum.copy(alpha = 0.72f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = NightSurface,
                border = BorderStroke(
                    2.dp,
                    if (uiState.isNewBest) CoinGold else RacerRed.copy(alpha = 0.8f)
                ),
                shadowElevation = 24.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (uiState.isNewBest) {
                        Surface(
                            color = CoinGold.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.5.dp, CoinGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = CoinGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_new_best),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoinGold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Text(
                        text = stringResource(R.string.label_game_over),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            letterSpacing = 2.sp
                        ),
                        color = RacerRed,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Big Hero Score Display
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(NightSurfaceHigh)
                            .border(1.dp, CrispCream.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.label_score),
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedLavender
                            )
                            Text(
                                text = uiState.score.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 52.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = CrispCream,
                                modifier = Modifier.testTag("gameover_score")
                            )
                            Text(
                                text = "${stringResource(R.string.label_best)}: ${uiState.bestScore}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoinGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Compact 3-stat run summary row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBadgeCard(
                            icon = Icons.Rounded.MonetizationOn,
                            tint = CoinGold,
                            value = "${uiState.coins}",
                            label = stringResource(R.string.label_coins),
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            icon = Icons.Rounded.Speed,
                            tint = TurboTeal,
                            value = "${uiState.topSpeedKmh}",
                            label = stringResource(R.string.label_speed_unit),
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            icon = Icons.Rounded.Bolt,
                            tint = SunsetOrange,
                            value = "${uiState.nearMisses}",
                            label = stringResource(R.string.label_near_miss),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    ArcadePrimaryButton(
                        text = stringResource(R.string.action_restart),
                        icon = Icons.Rounded.Refresh,
                        brush = Brush.horizontalGradient(
                            colors = listOf(RacerRedDeep, RacerRed, SunsetOrange, CoinGoldDeep)
                        ),
                        onClick = onRestart,
                        testTag = "restart_button"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("home_button"),
                        shape = RoundedCornerShape(25.dp),
                        border = BorderStroke(1.5.dp, CrispCream.copy(alpha = 0.30f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispCream)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_home),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadgeCard(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NightPlum.copy(alpha = 0.72f))
            .border(1.dp, tint.copy(alpha = 0.32f), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontFeatureSettings = "tnum"
            ),
            color = CrispCream
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MutedLavender,
            maxLines = 1
        )
    }
}

@Composable
private fun ArcadePrimaryButton(
    text: String,
    icon: ImageVector,
    brush: Brush,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(12.dp, RoundedCornerShape(29.dp))
            .clip(RoundedCornerShape(29.dp))
            .background(brush)
            .border(2.dp, CrispCream.copy(alpha = 0.85f), RoundedCornerShape(29.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = CrispCream),
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CrispCream,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.2.sp),
                color = CrispCream
            )
        }
    }
}

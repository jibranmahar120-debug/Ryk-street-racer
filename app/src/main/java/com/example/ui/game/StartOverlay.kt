package com.example.ui.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldDeep
import com.example.ui.theme.CrispCream
import com.example.ui.theme.NightPlum
import com.example.ui.theme.NightSurface
import com.example.ui.theme.RacerRed
import com.example.ui.theme.RacerRedDeep
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.TurboTeal

@Composable
fun StartOverlay(
    bestScore: Int,
    soundEnabled: Boolean,
    onStartClick: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_start_hero)
    } else {
        null
    }

    val pulseTransition = rememberInfiniteTransition(label = "start_cta_pulse")
    val ctaScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cta_scale"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed golden-hour racing cover art
        AsyncImage(
            model = R.drawable.img_start_hero,
            contentDescription = stringResource(R.string.cd_hero_banner),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Contrast scrims for crisp title readability and glowing bottom button
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to NightPlum.copy(alpha = 0.72f),
                            0.30f to NightPlum.copy(alpha = 0.28f),
                            0.62f to Color.Transparent,
                            0.80f to NightPlum.copy(alpha = 0.62f),
                            1.0f to NightPlum.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Foreground layout safely inside notch and navigation bar insets
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Best Score pill & Sound Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bestScore > 0) {
                    Surface(
                        color = NightSurface.copy(alpha = 0.80f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            CoinGold.copy(alpha = 0.7f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = CoinGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.label_best)} $bestScore",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoinGold
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NightSurface.copy(alpha = 0.78f))
                        .border(1.5.dp, CrispCream.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("start_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = stringResource(
                                if (soundEnabled) R.string.action_sound_on else R.string.action_sound_off
                            ),
                            tint = if (soundEnabled) TurboTeal else CrispCream.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Bold Racing Title Emblem
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -4f }
                        .shadow(12.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(RacerRedDeep, RacerRed, SunsetOrange)
                            )
                        )
                        .border(2.dp, CrispCream.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.title_ryk),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 46.sp,
                            letterSpacing = 4.sp,
                            shadow = Shadow(
                                color = NightPlum.copy(alpha = 0.85f),
                                offset = Offset(3f, 4f),
                                blurRadius = 6f
                            )
                        ),
                        color = CrispCream
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.title_street_racer),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 34.sp,
                        letterSpacing = 2.5.sp,
                        shadow = Shadow(
                            color = NightPlum.copy(alpha = 0.92f),
                            offset = Offset(0f, 5f),
                            blurRadius = 10f
                        )
                    ),
                    color = CoinGold,
                    textAlign = TextAlign.Center
                )

                // Checkered racing stripe accent bar
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(10) { idx ->
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (idx % 2 == 0) CrispCream else RacerRed
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Controls Hint Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlHintPill(
                    icon = Icons.Rounded.Swipe,
                    label = stringResource(R.string.hint_swipe)
                )
                ControlHintPill(
                    icon = Icons.Rounded.TouchApp,
                    label = stringResource(R.string.hint_tap)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Big Glowing Start Race CTA
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .height(64.dp)
                    .scale(ctaScale)
                    .shadow(18.dp, RoundedCornerShape(32.dp), ambientColor = RacerRed, spotColor = CoinGold)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(RacerRedDeep, RacerRed, SunsetOrange, CoinGoldDeep)
                        )
                    )
                    .border(
                        width = 2.5.dp,
                        color = CrispCream.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(32.dp)
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = CrispCream),
                        onClick = onStartClick
                    )
                    .testTag("start_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = CrispCream,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_start),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 1.6.sp,
                            shadow = Shadow(
                                color = NightPlum.copy(alpha = 0.65f),
                                offset = Offset(0f, 3f),
                                blurRadius = 4f
                            )
                        ),
                        color = CrispCream
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ControlHintPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Surface(
        color = NightSurface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.dp, CrispCream.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TurboTeal,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = CrispCream
            )
        }
    }
}

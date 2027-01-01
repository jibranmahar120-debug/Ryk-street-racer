package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RykRacerColorScheme = darkColorScheme(
    primary = RacerRed,
    onPrimary = CrispCream,
    primaryContainer = RacerRedDeep,
    onPrimaryContainer = CrispCream,
    secondary = CoinGold,
    onSecondary = NightPlum,
    secondaryContainer = SunsetOrange,
    onSecondaryContainer = NightPlum,
    tertiary = TurboTeal,
    onTertiary = NightPlum,
    background = NightPlum,
    onBackground = CrispCream,
    surface = NightSurface,
    onSurface = CrispCream,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = MutedLavender,
    error = RacerRedGlow,
    onError = NightPlum
)

@Composable
fun RykStreetRacerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RykRacerColorScheme,
        typography = AppTypography,
        content = content
    )
}

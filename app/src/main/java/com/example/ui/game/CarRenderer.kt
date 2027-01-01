package com.example.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.TrafficCarType
import com.example.ui.theme.BerrySport
import com.example.ui.theme.BerrySportDark
import com.example.ui.theme.ExhaustCyan
import com.example.ui.theme.ExhaustOrange
import com.example.ui.theme.LimeCoupe
import com.example.ui.theme.LimeCoupeDark
import com.example.ui.theme.OrangeVan
import com.example.ui.theme.OrangeVanDark
import com.example.ui.theme.RacerRed
import com.example.ui.theme.RacerRedDeep
import com.example.ui.theme.RacerRedGlow
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.RoyalBlueSedan
import com.example.ui.theme.ShadowTint
import com.example.ui.theme.TaxiYellow
import com.example.ui.theme.TaxiYellowDark
import com.example.ui.theme.TealHatch
import com.example.ui.theme.TealHatchDark
import com.example.ui.theme.WindshieldDark
import com.example.ui.theme.WindshieldGlare
import kotlin.math.sin

fun DrawScope.drawPlayerCar(
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    tiltDeg: Float,
    speedNorm: Float,
    revBoost: Float,
    animClock: Float,
    isDamaged: Boolean
) {
    rotate(degrees = tiltDeg, pivot = Offset(centerX, centerY)) {
        val left = centerX - width / 2f
        val top = centerY - height / 2f

        // Warm dual headlight beams projecting ahead
        if (!isDamaged) {
            val beamLen = height * (1.25f + speedNorm * 0.5f)
            val leftBeam = Path().apply {
                moveTo(left + width * 0.14f, top + height * 0.08f)
                lineTo(left - width * 0.14f, top - beamLen)
                lineTo(left + width * 0.42f, top - beamLen)
                lineTo(left + width * 0.30f, top + height * 0.08f)
                close()
            }
            val rightBeam = Path().apply {
                moveTo(left + width * 0.70f, top + height * 0.08f)
                lineTo(left + width * 0.58f, top - beamLen)
                lineTo(left + width * 1.14f, top - beamLen)
                lineTo(left + width * 0.86f, top + height * 0.08f)
                close()
            }
            val beamBrush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0x45FFF4B8)),
                startY = top - beamLen,
                endY = top + height * 0.08f
            )
            drawPath(leftBeam, beamBrush)
            drawPath(rightBeam, beamBrush)
        }

        // Animated twin exhaust flames
        if (!isDamaged) {
            val flamePower = (0.35f + speedNorm * 0.75f + revBoost * 0.8f).coerceIn(0f, 1.4f)
            val flicker = 0.78f + 0.22f * sin(animClock * 42f)
            val flameLen = height * 0.24f * flamePower * flicker
            val flameColor = if (speedNorm > 0.52f || revBoost > 0.28f) ExhaustCyan else ExhaustOrange
            for (exOffset in listOf(0.32f, 0.68f)) {
                val exX = left + width * exOffset
                val flamePath = Path().apply {
                    moveTo(exX - width * 0.065f, top + height * 0.98f)
                    lineTo(exX, top + height * 0.98f + flameLen)
                    lineTo(exX + width * 0.065f, top + height * 0.98f)
                    close()
                }
                drawPath(flamePath, flameColor.copy(alpha = 0.88f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.82f),
                    radius = width * 0.042f,
                    center = Offset(exX, top + height * 0.99f + flameLen * 0.22f)
                )
            }
        }

        // Grounded soft drop shadow
        drawRoundRect(
            color = ShadowTint,
            topLeft = Offset(left - width * 0.06f, top + height * 0.055f),
            size = Size(width * 1.16f, height * 1.03f),
            cornerRadius = CornerRadius(width * 0.28f, width * 0.28f)
        )

        // Four chunky racing tires
        val tireW = width * 0.14f
        val tireH = height * 0.21f
        val tireOffsets = listOf(
            Offset(left - tireW * 0.35f, top + height * 0.13f),
            Offset(left + width - tireW * 0.65f, top + height * 0.13f),
            Offset(left - tireW * 0.35f, top + height * 0.65f),
            Offset(left + width - tireW * 0.65f, top + height * 0.65f)
        )
        tireOffsets.forEach { tPos ->
            drawRoundRect(
                color = Color(0xFF14151B),
                topLeft = tPos,
                size = Size(tireW, tireH),
                cornerRadius = CornerRadius(tireW * 0.35f, tireW * 0.35f)
            )
        }

        // Side mirrors
        val mirrorColor = if (isDamaged) Color(0xFF7B1622) else RacerRedDeep
        drawRoundRect(
            color = mirrorColor,
            topLeft = Offset(left - width * 0.10f, top + height * 0.32f),
            size = Size(width * 0.13f, height * 0.065f),
            cornerRadius = CornerRadius(width * 0.05f, width * 0.05f)
        )
        drawRoundRect(
            color = mirrorColor,
            topLeft = Offset(left + width * 0.97f, top + height * 0.32f),
            size = Size(width * 0.13f, height * 0.065f),
            cornerRadius = CornerRadius(width * 0.05f, width * 0.05f)
        )

        // Main glossy red chassis
        val bodyBrush = Brush.horizontalGradient(
            colors = if (isDamaged) {
                listOf(Color(0xFF5C111B), Color(0xFF941B29), Color(0xFF5C111B))
            } else {
                listOf(RacerRedDeep, RacerRed, RacerRedGlow, RacerRed, RacerRedDeep)
            },
            startX = left,
            endX = left + width
        )
        drawRoundRect(
            brush = bodyBrush,
            topLeft = Offset(left, top),
            size = Size(width, height),
            cornerRadius = CornerRadius(width * 0.28f, width * 0.26f)
        )

        // Outer body highlight rim
        drawRoundRect(
            color = Color.White.copy(alpha = 0.28f),
            topLeft = Offset(left + 2f, top + 2f),
            size = Size(width - 4f, height - 4f),
            cornerRadius = CornerRadius(width * 0.27f, width * 0.25f),
            style = Stroke(width = 2.2f)
        )

        // Twin iconic white racing stripes running nose to tail
        val stripeW = width * 0.115f
        val stripeGap = width * 0.055f
        drawRect(
            color = Color(0xFFFFFBF2).copy(alpha = if (isDamaged) 0.5f else 0.96f),
            topLeft = Offset(centerX - stripeGap / 2f - stripeW, top + height * 0.03f),
            size = Size(stripeW, height * 0.94f)
        )
        drawRect(
            color = Color(0xFFFFFBF2).copy(alpha = if (isDamaged) 0.5f else 0.96f),
            topLeft = Offset(centerX + stripeGap / 2f, top + height * 0.03f),
            size = Size(stripeW, height * 0.94f)
        )

        // Hood vents for aggressive street-racer detail
        drawRoundRect(
            color = Color(0xFF5C0A15),
            topLeft = Offset(left + width * 0.14f, top + height * 0.15f),
            size = Size(width * 0.14f, height * 0.09f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFF5C0A15),
            topLeft = Offset(left + width * 0.72f, top + height * 0.15f),
            size = Size(width * 0.14f, height * 0.09f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Dark tinted front windshield with crisp diagonal glare
        val windshieldPath = Path().apply {
            moveTo(left + width * 0.15f, top + height * 0.28f)
            lineTo(left + width * 0.85f, top + height * 0.28f)
            lineTo(left + width * 0.79f, top + height * 0.45f)
            lineTo(left + width * 0.21f, top + height * 0.45f)
            close()
        }
        drawPath(windshieldPath, WindshieldDark)
        val glarePath = Path().apply {
            moveTo(left + width * 0.24f, top + height * 0.295f)
            lineTo(left + width * 0.42f, top + height * 0.295f)
            lineTo(left + width * 0.34f, top + height * 0.435f)
            lineTo(left + width * 0.23f, top + height * 0.435f)
            close()
        }
        drawPath(glarePath, WindshieldGlare)

        // Sculpted red cabin roof
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(if (isDamaged) Color(0xFF7D1622) else RacerRedGlow, if (isDamaged) Color(0xFF520E18) else RacerRed),
                startY = top + height * 0.44f,
                endY = top + height * 0.69f
            ),
            topLeft = Offset(left + width * 0.19f, top + height * 0.45f),
            size = Size(width * 0.62f, height * 0.24f),
            cornerRadius = CornerRadius(width * 0.10f, width * 0.10f)
        )
        // Stripes over roof
        drawRect(
            color = Color(0xFFFFFBF2).copy(alpha = if (isDamaged) 0.5f else 0.96f),
            topLeft = Offset(centerX - stripeGap / 2f - stripeW, top + height * 0.45f),
            size = Size(stripeW, height * 0.24f)
        )
        drawRect(
            color = Color(0xFFFFFBF2).copy(alpha = if (isDamaged) 0.5f else 0.96f),
            topLeft = Offset(centerX + stripeGap / 2f, top + height * 0.45f),
            size = Size(stripeW, height * 0.24f)
        )

        // Rear windshield
        val rearGlass = Path().apply {
            moveTo(left + width * 0.21f, top + height * 0.69f)
            lineTo(left + width * 0.79f, top + height * 0.69f)
            lineTo(left + width * 0.84f, top + height * 0.82f)
            lineTo(left + width * 0.16f, top + height * 0.82f)
            close()
        }
        drawPath(rearGlass, WindshieldDark)

        // Sporty rear GT spoiler wing
        drawRoundRect(
            color = Color(0xFF7A0A18),
            topLeft = Offset(left + width * 0.04f, top + height * 0.86f),
            size = Size(width * 0.92f, height * 0.085f),
            cornerRadius = CornerRadius(width * 0.06f, width * 0.06f)
        )
        drawRoundRect(
            color = if (isDamaged) Color(0xFF5A0E18) else RacerRed,
            topLeft = Offset(left + width * 0.07f, top + height * 0.875f),
            size = Size(width * 0.86f, height * 0.048f),
            cornerRadius = CornerRadius(width * 0.04f, width * 0.04f)
        )

        // Glowing front headlights
        drawRoundRect(
            color = Color(0xFFFFF6B3),
            topLeft = Offset(left + width * 0.08f, top + height * 0.025f),
            size = Size(width * 0.22f, height * 0.055f),
            cornerRadius = CornerRadius(width * 0.04f, width * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFFFFF6B3),
            topLeft = Offset(left + width * 0.70f, top + height * 0.025f),
            size = Size(width * 0.22f, height * 0.055f),
            cornerRadius = CornerRadius(width * 0.04f, width * 0.04f)
        )

        // Glowing crimson brake / tail lights
        drawRoundRect(
            color = Color(0xFFFF2442),
            topLeft = Offset(left + width * 0.09f, top + height * 0.94f),
            size = Size(width * 0.24f, height * 0.042f),
            cornerRadius = CornerRadius(width * 0.03f, width * 0.03f)
        )
        drawRoundRect(
            color = Color(0xFFFF2442),
            topLeft = Offset(left + width * 0.67f, top + height * 0.94f),
            size = Size(width * 0.24f, height * 0.042f),
            cornerRadius = CornerRadius(width * 0.03f, width * 0.03f)
        )
    }
}

fun DrawScope.drawTrafficCar(
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    type: TrafficCarType
) {
    val left = centerX - width / 2f
    val top = centerY - height / 2f

    val (primary, dark) = when (type) {
        TrafficCarType.TAXI -> TaxiYellow to TaxiYellowDark
        TrafficCarType.HATCHBACK -> TealHatch to TealHatchDark
        TrafficCarType.VAN -> OrangeVan to OrangeVanDark
        TrafficCarType.SEDAN -> RoyalBlueSedan to RoyalBlueDark
        TrafficCarType.COUPE -> LimeCoupe to LimeCoupeDark
        TrafficCarType.MUSCLE -> BerrySport to BerrySportDark
    }

    // Soft shadow
    drawRoundRect(
        color = ShadowTint,
        topLeft = Offset(left - width * 0.04f, top + height * 0.05f),
        size = Size(width * 1.11f, height * 1.02f),
        cornerRadius = CornerRadius(width * 0.24f, width * 0.24f)
    )

    // Wheels
    val tireW = width * 0.13f
    val tireH = height * 0.19f
    for (tx in listOf(left - tireW * 0.3f, left + width - tireW * 0.7f)) {
        for (ty in listOf(top + height * 0.14f, top + height * 0.66f)) {
            drawRoundRect(
                color = Color(0xFF15171F),
                topLeft = Offset(tx, ty),
                size = Size(tireW, tireH),
                cornerRadius = CornerRadius(tireW * 0.35f, tireW * 0.35f)
            )
        }
    }

    // Main car body
    val bodyCorner = if (type == TrafficCarType.VAN) width * 0.18f else width * 0.25f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(dark, primary, primary.copy(alpha = 0.92f), primary, dark),
            startX = left,
            endX = left + width
        ),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(bodyCorner, bodyCorner)
    )

    // Subtle specular highlight outline
    drawRoundRect(
        color = Color.White.copy(alpha = 0.22f),
        topLeft = Offset(left + 2f, top + 2f),
        size = Size(width - 4f, height - 4f),
        cornerRadius = CornerRadius(bodyCorner, bodyCorner),
        style = Stroke(width = 1.8f)
    )

    // Windshield & roof proportions tailored per car type
    if (type == TrafficCarType.VAN) {
        drawRoundRect(
            color = WindshieldDark,
            topLeft = Offset(left + width * 0.12f, top + height * 0.11f),
            size = Size(width * 0.76f, height * 0.15f),
            cornerRadius = CornerRadius(width * 0.08f, width * 0.08f)
        )
        // Cargo roof panel with subtle ribs
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(left + width * 0.14f, top + height * 0.30f),
            size = Size(width * 0.72f, height * 0.58f),
            cornerRadius = CornerRadius(width * 0.08f, width * 0.08f)
        )
        for (rib in listOf(0.42f, 0.56f, 0.70f)) {
            drawLine(
                color = dark.copy(alpha = 0.35f),
                start = Offset(left + width * 0.20f, top + height * rib),
                end = Offset(left + width * 0.80f, top + height * rib),
                strokeWidth = 3f
            )
        }
    } else {
        // Front windshield
        val fGlass = Path().apply {
            moveTo(left + width * 0.15f, top + height * 0.22f)
            lineTo(left + width * 0.85f, top + height * 0.22f)
            lineTo(left + width * 0.79f, top + height * 0.39f)
            lineTo(left + width * 0.21f, top + height * 0.39f)
            close()
        }
        drawPath(fGlass, WindshieldDark)
        // Windshield glare
        val glare = Path().apply {
            moveTo(left + width * 0.25f, top + height * 0.24f)
            lineTo(left + width * 0.42f, top + height * 0.24f)
            lineTo(left + width * 0.36f, top + height * 0.37f)
            lineTo(left + width * 0.24f, top + height * 0.37f)
            close()
        }
        drawPath(glare, WindshieldGlare)

        // Roof
        drawRoundRect(
            color = primary,
            topLeft = Offset(left + width * 0.18f, top + height * 0.39f),
            size = Size(width * 0.64f, height * 0.31f),
            cornerRadius = CornerRadius(width * 0.08f, width * 0.08f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.18f),
            topLeft = Offset(left + width * 0.22f, top + height * 0.42f),
            size = Size(width * 0.56f, height * 0.25f),
            cornerRadius = CornerRadius(width * 0.06f, width * 0.06f)
        )

        // Rear glass
        val rGlass = Path().apply {
            moveTo(left + width * 0.21f, top + height * 0.70f)
            lineTo(left + width * 0.79f, top + height * 0.70f)
            lineTo(left + width * 0.84f, top + height * 0.84f)
            lineTo(left + width * 0.16f, top + height * 0.84f)
            close()
        }
        drawPath(rGlass, WindshieldDark)

        // Unique detail per vehicle type
        when (type) {
            TrafficCarType.TAXI -> {
                // Iconic roof taxi sign
                drawRoundRect(
                    color = Color(0xFF1A1A1A),
                    topLeft = Offset(centerX - width * 0.19f, top + height * 0.48f),
                    size = Size(width * 0.38f, height * 0.11f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color(0xFFFFF59D),
                    topLeft = Offset(centerX - width * 0.14f, top + height * 0.50f),
                    size = Size(width * 0.28f, height * 0.07f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            TrafficCarType.MUSCLE, TrafficCarType.COUPE -> {
                // Single sporty center racing stripe
                drawRect(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = Offset(centerX - width * 0.07f, top + height * 0.04f),
                    size = Size(width * 0.14f, height * 0.18f)
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = Offset(centerX - width * 0.07f, top + height * 0.84f),
                    size = Size(width * 0.14f, height * 0.12f)
                )
            }
            else -> {}
        }
    }

    // Tail lights facing player (super readable silhouette!)
    drawRoundRect(
        color = Color(0xFFFF364D),
        topLeft = Offset(left + width * 0.10f, top + height * 0.92f),
        size = Size(width * 0.22f, height * 0.052f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = Color(0xFFFF364D),
        topLeft = Offset(left + width * 0.68f, top + height * 0.92f),
        size = Size(width * 0.22f, height * 0.052f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Front headlights
    drawRoundRect(
        color = Color(0xFFFFF7C2),
        topLeft = Offset(left + width * 0.10f, top + height * 0.025f),
        size = Size(width * 0.20f, height * 0.04f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = Color(0xFFFFF7C2),
        topLeft = Offset(left + width * 0.70f, top + height * 0.025f),
        size = Size(width * 0.20f, height * 0.04f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

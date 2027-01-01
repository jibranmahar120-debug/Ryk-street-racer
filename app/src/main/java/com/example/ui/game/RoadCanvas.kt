package com.example.ui.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.res.ResourcesCompat
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.game.GameConstants
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.ParticleColor
import com.example.game.SceneryProp
import com.example.game.SceneryType
import com.example.ui.theme.AsphaltBase
import com.example.ui.theme.AsphaltEdge
import com.example.ui.theme.AsphaltLaneHighlight
import com.example.ui.theme.CanalTeal
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldDeep
import com.example.ui.theme.CoinGoldShine
import com.example.ui.theme.CurbRed
import com.example.ui.theme.CurbWhite
import com.example.ui.theme.DesertSandLight
import com.example.ui.theme.DesertSandWarm
import com.example.ui.theme.ExhaustCyan
import com.example.ui.theme.ExhaustOrange
import com.example.ui.theme.GrassBright
import com.example.ui.theme.GrassDeep
import com.example.ui.theme.LaneStripeWhite
import com.example.ui.theme.PalmLeafBright
import com.example.ui.theme.PalmLeafDark
import com.example.ui.theme.PalmTrunk
import com.example.ui.theme.RacerRed
import com.example.ui.theme.RoadLineYellow
import com.example.ui.theme.ShadowTint
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.TurboTeal
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RoadCanvas(
    engine: GameEngine,
    frameTick: Long,
    roadContentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val popupTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.russo_one) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }
    val textPaint = remember(popupTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = popupTypeface
        }
    }
    val shadowTextPaint = remember(popupTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = popupTypeface
            color = android.graphics.Color.argb(185, 19, 15, 33)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = roadContentDescription }
    ) {
        // Subscribe this draw phase cleanly to frame ticks
        val tick = frameTick
        if (tick < 0L) return@Canvas

        val w = size.width
        val h = size.height

        // Adaptive highway width: fills comfortably on phones, centered nicely on tablets
        val roadWidth = (w * 0.78f).coerceAtMost(h * 0.58f).coerceAtLeast(220f)
        val roadLeft = (w - roadWidth) / 2f
        val roadRight = roadLeft + roadWidth
        val laneW = roadWidth / GameConstants.LANE_COUNT
        val curbW = (roadWidth * 0.042f).coerceIn(10f, 20f)

        // Screen shake on impact / near-miss
        val shakeMag = engine.screenShake * 18f
        val shakeX = if (shakeMag > 0.2f) sin(engine.animClock * 95f) * shakeMag else 0f
        val shakeY = if (shakeMag > 0.2f) cos(engine.animClock * 110f) * shakeMag * 0.7f else 0f

        translate(left = shakeX, top = shakeY) {
            // 1. Lush golden-hour desert + emerald grass roadside shoulders
            drawRoadsideEnvironment(w, h, roadLeft, roadRight, curbW, engine.roadScroll)

            // 2. Crisp red-and-white racing curbs along both road edges
            drawRacingCurbs(roadLeft, roadRight, curbW, h, engine.roadScroll)

            // 3. Three-lane asphalt surface with subtle lane sheen
            drawAsphaltHighway(roadLeft, roadWidth, laneW, h, engine.roadScroll)

            // 4. Tire skid marks from quick lane changes
            for (i in engine.skidMarks.indices) {
                val mark = engine.skidMarks[i]
                val mx = roadLeft + mark.x * laneW
                val my = mark.y * h
                drawCircle(
                    color = Color(0xFF0E1017).copy(alpha = mark.alpha.coerceIn(0f, 0.45f)),
                    radius = laneW * 0.042f,
                    center = Offset(mx, my)
                )
            }

            // 5. Animated golden coins
            for (i in engine.coins.indices) {
                val coin = engine.coins[i]
                val cx = roadLeft + (coin.lane + 0.5f + coin.xOffset) * laneW
                val cy = coin.y * h
                val coinRadius = laneW * 0.19f
                val spinScale = engine.getCoinSpinScale(coin)
                drawGoldenCoin(cx, cy, coinRadius, spinScale, engine.animClock + coin.phaseOffset)
            }

            // 6. Colorful traffic vehicles
            val baseCarW = laneW * 0.62f
            val baseCarH = h * GameConstants.PLAYER_HALF_HEIGHT * 2f
            for (i in engine.trafficCars.indices) {
                val car = engine.trafficCars[i]
                val cx = roadLeft + (car.lane + 0.5f) * laneW
                val cy = car.y * h
                drawTrafficCar(
                    centerX = cx,
                    centerY = cy,
                    width = baseCarW * car.type.widthFactor,
                    height = baseCarH * car.type.heightFactor,
                    type = car.type
                )
            }

            // 7. Player's signature glossy red sports car
            if (engine.isPlayerVisible) {
                val playerCx = roadLeft + (engine.playerLanePos + 0.5f) * laneW
                val playerCy = GameConstants.PLAYER_Y * h
                drawPlayerCar(
                    centerX = playerCx,
                    centerY = playerCy,
                    width = baseCarW * 1.04f,
                    height = baseCarH * 1.04f,
                    tiltDeg = engine.playerTiltDeg,
                    speedNorm = engine.speedNormalized,
                    revBoost = engine.revBoost,
                    animClock = engine.animClock,
                    isDamaged = engine.phase == GamePhase.CRASHING || engine.phase == GamePhase.GAME_OVER
                )
            }

            // 8. Roadside palm trees, lamps, bushes, and colorful billboards
            for (i in engine.sceneryProps.indices) {
                drawSceneryProp(
                    prop = engine.sceneryProps[i],
                    roadLeft = roadLeft,
                    roadRight = roadRight,
                    curbW = curbW,
                    canvasW = w,
                    canvasH = h,
                    animClock = engine.animClock
                )
            }

            // 9. Exhaust sparks, coin bursts, crash fire & shockwaves
            for (i in engine.particles.indices) {
                val p = engine.particles[i]
                val progress = 1f - (p.life / p.maxLife).coerceIn(0f, 1f)
                val alpha = (1f - progress).coerceIn(0f, 1f)
                val px = roadLeft + p.x * laneW
                val py = p.y * h
                val color = when (p.colorType) {
                    ParticleColor.GOLD -> CoinGold
                    ParticleColor.SPARK_YELLOW -> Color(0xFFFFF176)
                    ParticleColor.FIRE_ORANGE -> ExhaustOrange
                    ParticleColor.FIRE_RED -> RacerRed
                    ParticleColor.SMOKE -> Color(0xFFB0B7C6)
                    ParticleColor.DEBRIS_RED -> Color(0xFFFF4052)
                    ParticleColor.TEAL_SPARK -> ExhaustCyan
                }

                if (p.isRing) {
                    drawCircle(
                        color = color.copy(alpha = alpha * 0.85f),
                        radius = p.size * laneW * 2.2f,
                        center = Offset(px, py),
                        style = Stroke(width = (10f * alpha).coerceAtLeast(2f))
                    )
                } else {
                    drawCircle(
                        color = color.copy(alpha = alpha * if (p.colorType == ParticleColor.SMOKE) 0.52f else 0.94f),
                        radius = p.size * laneW * 1.15f,
                        center = Offset(px, py)
                    )
                }
            }

            // 10. Dynamic arcade speed lines along outer edges at high speed
            val speedNorm = engine.speedNormalized
            if (speedNorm > 0.25f && engine.phase == GamePhase.PLAYING) {
                val lineAlpha = ((speedNorm - 0.25f) / 0.75f) * 0.36f
                val count = 10
                val streakLen = h * (0.09f + speedNorm * 0.14f)
                for (i in 0 until count) {
                    val isLeft = i % 2 == 0
                    val x = if (isLeft) {
                        roadLeft + ((i * 19) % 45) * 0.002f * roadWidth
                    } else {
                        roadRight - ((i * 23) % 45) * 0.002f * roadWidth
                    }
                    val offset = ((engine.roadScroll * 2.2f + i * 0.17f) % 1.2f) * h - streakLen
                    drawLine(
                        color = Color.White.copy(alpha = lineAlpha),
                        start = Offset(x, offset),
                        end = Offset(x, offset + streakLen),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 11. Floating arcade score popups (+15, +25 CLOSE!, SPEED UP!)
            for (i in engine.floatingTexts.indices) {
                val ft = engine.floatingTexts[i]
                val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                val fx = roadLeft + ft.x * laneW
                val fy = ft.y * h
                val sizePx = (laneW * 0.21f).coerceIn(24f, 44f)
                val textColor = if (ft.isGold) CoinGold else TurboTeal

                shadowTextPaint.textSize = sizePx
                shadowTextPaint.alpha = (alpha * 190).toInt()
                textPaint.textSize = sizePx
                textPaint.color = textColor.copy(alpha = alpha).toArgb()

                drawContext.canvas.nativeCanvas.drawText(ft.text, fx + 2f, fy + 3f, shadowTextPaint)
                drawContext.canvas.nativeCanvas.drawText(ft.text, fx, fy, textPaint)
            }
        }

        // 12. Full-screen crash / speed-up flash overlay
        if (engine.flashAlpha > 0.01f) {
            val flashColor = if (engine.phase == GamePhase.CRASHING) Color(0xFFFFD8A8) else TurboTeal
            drawRect(color = flashColor.copy(alpha = engine.flashAlpha.coerceIn(0f, 0.7f)))
        }
    }
}

private fun DrawScope.drawRoadsideEnvironment(
    w: Float,
    h: Float,
    roadLeft: Float,
    roadRight: Float,
    curbW: Float,
    roadScroll: Float
) {
    // Sunlit golden desert sand outer base
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(DesertSandWarm, DesertSandLight, DesertSandWarm),
            startX = 0f,
            endX = w
        ),
        size = Size(w, h)
    )

    // Lush emerald palm-belt grass strips flanking the highway
    val grassStripW = (roadLeft - curbW).coerceAtMost(w * 0.16f)
    if (grassStripW > 0f) {
        val leftGrassStart = roadLeft - curbW - grassStripW
        drawRect(
            color = GrassBright,
            topLeft = Offset(leftGrassStart, 0f),
            size = Size(grassStripW, h)
        )
        drawRect(
            color = GrassBright,
            topLeft = Offset(roadRight + curbW, 0f),
            size = Size(grassStripW, h)
        )

        // Scrolling mowing-stripe bands for vibrant sense of motion
        val stripePeriod = h * 0.16f
        val offset = ((roadScroll * h * 1.15f) % stripePeriod)
        var y = offset - stripePeriod
        while (y < h + stripePeriod) {
            drawRect(
                color = GrassDeep.copy(alpha = 0.42f),
                topLeft = Offset(leftGrassStart, y),
                size = Size(grassStripW, stripePeriod * 0.5f)
            )
            drawRect(
                color = GrassDeep.copy(alpha = 0.42f),
                topLeft = Offset(roadRight + curbW, y),
                size = Size(grassStripW, stripePeriod * 0.5f)
            )
            y += stripePeriod
        }

        // Cool turquoise irrigation canal ribbon on wide/tablet screens
        val extraSpace = leftGrassStart
        if (extraSpace > 36f) {
            val canalW = (extraSpace * 0.28f).coerceAtMost(48f)
            drawRect(
                color = CanalTeal.copy(alpha = 0.72f),
                topLeft = Offset(leftGrassStart - canalW - 10f, 0f),
                size = Size(canalW, h)
            )
            drawRect(
                color = CanalTeal.copy(alpha = 0.72f),
                topLeft = Offset(roadRight + curbW + grassStripW + 10f, 0f),
                size = Size(canalW, h)
            )
        }
    }
}

private fun DrawScope.drawRacingCurbs(
    roadLeft: Float,
    roadRight: Float,
    curbW: Float,
    h: Float,
    roadScroll: Float
) {
    val segH = h * 0.068f
    val period = segH * 2f
    val offset = ((roadScroll * h * 1.15f) % period)
    var y = offset - period
    var idx = 0
    while (y < h + period) {
        val cColor = if (idx % 2 == 0) CurbRed else CurbWhite
        // Left curb
        drawRect(
            color = cColor,
            topLeft = Offset(roadLeft - curbW, y),
            size = Size(curbW, segH + 1f)
        )
        // Right curb
        drawRect(
            color = cColor,
            topLeft = Offset(roadRight, y),
            size = Size(curbW, segH + 1f)
        )
        y += segH
        idx++
    }
}

private fun DrawScope.drawAsphaltHighway(
    roadLeft: Float,
    roadWidth: Float,
    laneW: Float,
    h: Float,
    roadScroll: Float
) {
    // Rich shaded tarmac
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(AsphaltEdge, AsphaltBase, AsphaltLaneHighlight, AsphaltBase, AsphaltEdge),
            startX = roadLeft,
            endX = roadLeft + roadWidth
        ),
        topLeft = Offset(roadLeft, 0f),
        size = Size(roadWidth, h)
    )

    // Subtle sunlit asphalt sheen lines scrolling down
    val gritPeriod = h * 0.22f
    val gritOffset = ((roadScroll * h * 1.15f) % gritPeriod)
    var gy = gritOffset - gritPeriod
    while (gy < h + gritPeriod) {
        drawRect(
            color = Color.White.copy(alpha = 0.028f),
            topLeft = Offset(roadLeft + 8f, gy),
            size = Size(roadWidth - 16f, gritPeriod * 0.14f)
        )
        gy += gritPeriod
    }

    // Solid golden shoulder edge lines
    val edgeLineW = (roadWidth * 0.014f).coerceIn(4f, 8f)
    drawRect(
        color = RoadLineYellow,
        topLeft = Offset(roadLeft + edgeLineW * 1.1f, 0f),
        size = Size(edgeLineW, h)
    )
    drawRect(
        color = RoadLineYellow,
        topLeft = Offset(roadLeft + roadWidth - edgeLineW * 2.1f, 0f),
        size = Size(edgeLineW, h)
    )

    // Dashed crisp white lane dividers between the 3 lanes
    val dashLen = h * 0.072f
    val dashGap = h * 0.058f
    val period = dashLen + dashGap
    val offset = ((roadScroll * h * 1.15f) % period)
    val dashW = (roadWidth * 0.018f).coerceIn(5f, 10f)

    for (laneDivider in 1 until GameConstants.LANE_COUNT) {
        val dx = roadLeft + laneDivider * laneW - dashW / 2f
        var dy = offset - period
        while (dy < h + period) {
            drawRoundRect(
                color = LaneStripeWhite.copy(alpha = 0.90f),
                topLeft = Offset(dx, dy),
                size = Size(dashW, dashLen),
                cornerRadius = CornerRadius(dashW * 0.4f, dashW * 0.4f)
            )
            dy += period
        }
    }
}

private fun DrawScope.drawGoldenCoin(
    cx: Float,
    cy: Float,
    radius: Float,
    spinScaleX: Float,
    clock: Float
) {
    val bobY = cy + sin(clock * 4f) * (radius * 0.12f)
    val halfW = radius * spinScaleX

    // Radiant coin halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(CoinGold.copy(alpha = 0.48f), Color.Transparent),
            center = Offset(cx, bobY),
            radius = radius * 1.55f
        ),
        radius = radius * 1.55f,
        center = Offset(cx, bobY)
    )

    // Outer bronze/amber rim
    drawOval(
        color = CoinGoldDeep,
        topLeft = Offset(cx - halfW, bobY - radius),
        size = Size(halfW * 2f, radius * 2f)
    )

    // Bright gold face
    drawOval(
        color = CoinGold,
        topLeft = Offset(cx - halfW * 0.84f, bobY - radius * 0.84f),
        size = Size(halfW * 1.68f, radius * 1.68f)
    )

    // Glossy inner shine ring
    if (spinScaleX > 0.36f) {
        drawOval(
            color = CoinGoldShine.copy(alpha = 0.9f),
            topLeft = Offset(cx - halfW * 0.42f, bobY - radius * 0.42f),
            size = Size(halfW * 0.84f, radius * 0.84f)
        )
        drawOval(
            color = CoinGold,
            topLeft = Offset(cx - halfW * 0.25f, bobY - radius * 0.25f),
            size = Size(halfW * 0.50f, radius * 0.50f)
        )
    }
}

private fun DrawScope.drawSceneryProp(
    prop: SceneryProp,
    roadLeft: Float,
    roadRight: Float,
    curbW: Float,
    canvasW: Float,
    canvasH: Float,
    animClock: Float
) {
    val py = prop.y * canvasH
    val outerMargin = (roadLeft - curbW).coerceAtLeast(16f)
    val xFromEdge = (curbW * 1.4f + outerMargin * 0.46f * prop.depthOffset)
        .coerceAtMost(outerMargin - 8f)
    val px = if (prop.side < 0) {
        (roadLeft - xFromEdge).coerceAtLeast(8f)
    } else {
        (roadRight + xFromEdge).coerceAtMost(canvasW - 8f)
    }

    val baseScale = (outerMargin / 72f).coerceIn(0.65f, 1.45f)

    when (prop.type) {
        SceneryType.PALM_TREE -> {
            val r = 24f * baseScale
            val sway = sin(animClock * 2.1f + prop.id) * 3f
            // Soft cast shadow
            drawCircle(
                color = ShadowTint.copy(alpha = 0.25f),
                radius = r * 0.95f,
                center = Offset(px + 9f * baseScale, py + 10f * baseScale)
            )
            // 6 vibrant palm fronds radiating from crown
            val frondCount = 6
            for (f in 0 until frondCount) {
                val angle = (f.toFloat() / frondCount) * Math.PI.toFloat() * 2f + prop.id * 0.5f + sway * 0.02f
                val tipX = px + cos(angle) * r * 1.25f
                val tipY = py + sin(angle) * r * 1.25f
                val perpX = -sin(angle) * r * 0.36f
                val perpY = cos(angle) * r * 0.36f
                val frond = Path().apply {
                    moveTo(px, py)
                    quadraticTo(
                        px + cos(angle) * r * 0.62f + perpX,
                        py + sin(angle) * r * 0.62f + perpY,
                        tipX,
                        tipY
                    )
                    quadraticTo(
                        px + cos(angle) * r * 0.62f - perpX,
                        py + sin(angle) * r * 0.62f - perpY,
                        px,
                        py
                    )
                    close()
                }
                drawPath(frond, if (f % 2 == 0) PalmLeafBright else PalmLeafDark)
            }
            // Coconuts / crown center
            drawCircle(
                color = PalmTrunk,
                radius = r * 0.25f,
                center = Offset(px, py)
            )
        }

        SceneryType.BUSH_CLUSTER -> {
            val r = 13f * baseScale
            drawCircle(ShadowTint.copy(alpha = 0.22f), r * 1.05f, Offset(px + 4f, py + 5f))
            drawCircle(PalmLeafDark, r * 0.95f, Offset(px - r * 0.4f, py + r * 0.2f))
            drawCircle(PalmLeafBright, r, Offset(px + r * 0.2f, py))
            drawCircle(Color(0xFFFF6E91), r * 0.28f, Offset(px + r * 0.2f, py - r * 0.2f))
        }

        SceneryType.STREET_LAMP -> {
            val lampX = if (prop.side < 0) roadLeft - curbW * 1.35f else roadRight + curbW * 1.35f
            val poleColor = Color(0xFF474C61)
            val armEndX = if (prop.side < 0) lampX + curbW * 1.1f else lampX - curbW * 1.1f
            drawLine(
                color = poleColor,
                start = Offset(lampX, py),
                end = Offset(armEndX, py),
                strokeWidth = 5f * baseScale.coerceAtMost(1.2f),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = poleColor,
                radius = 5f * baseScale.coerceAtMost(1.2f),
                center = Offset(lampX, py)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99FFF0A8), Color.Transparent),
                    center = Offset(armEndX, py),
                    radius = 22f * baseScale
                ),
                radius = 22f * baseScale,
                center = Offset(armEndX, py)
            )
            drawCircle(
                color = Color(0xFFFFF8C4),
                radius = 5f * baseScale.coerceAtMost(1.2f),
                center = Offset(armEndX, py)
            )
        }

        SceneryType.BILLBOARD -> {
            val boardW = 24f * baseScale
            val boardH = 38f * baseScale
            val accent = if (prop.side < 0) TurboTeal else SunsetOrange
            drawRoundRect(
                color = ShadowTint.copy(alpha = 0.28f),
                topLeft = Offset(px - boardW / 2f + 4f, py - boardH / 2f + 5f),
                size = Size(boardW, boardH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = Color(0xFF231D3B),
                topLeft = Offset(px - boardW / 2f, py - boardH / 2f),
                size = Size(boardW, boardH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(px - boardW * 0.34f, py - boardH * 0.34f),
                size = Size(boardW * 0.68f, boardH * 0.68f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

package com.example.game

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Frame-rate-independent simulation engine for RYK Street Racer.
 * Mutates internal collections in place to keep per-frame GC allocation minimal.
 */
class GameEngine(
    private val random: Random = Random.Default,
    private val onSoundEvent: (GameSoundEvent) -> Unit = {}
) {
    var phase: GamePhase = GamePhase.READY
        private set

    // Player state
    var targetLane: Int = GameConstants.DEFAULT_LANE
        private set
    var playerLanePos: Float = GameConstants.DEFAULT_LANE.toFloat()
        private set
    var playerTiltDeg: Float = 0f
        private set

    // Motion & progression
    var speed: Float = GameConstants.INITIAL_SPEED
        private set
    var roadScroll: Float = 0f
        private set
    var elapsedPlayTime: Float = 0f
        private set
    var animClock: Float = 0f
        private set

    // Scoring & feedback
    private var distanceScore: Float = 0f
    var bonusScore: Int = 0
        private set
    var score: Int = 0
        private set
    var coinsCollected: Int = 0
        private set
    var nearMisses: Int = 0
        private set
    var topSpeedKmh: Int = (GameConstants.INITIAL_SPEED * GameConstants.SPEED_TO_KMH_FACTOR).toInt()
        private set
    var speedTier: Int = 0
        private set

    // Juice / FX state
    var screenShake: Float = 0f
        private set
    var flashAlpha: Float = 0f
        private set
    var crashTimer: Float = 0f
        private set
    var revBoost: Float = 0f
        private set
    var isPlayerVisible: Boolean = true
        private set

    // Active world objects
    val trafficCars: MutableList<TrafficCar> = ArrayList(24)
    val coins: MutableList<Coin> = ArrayList(32)
    val particles: MutableList<Particle> = ArrayList(96)
    val floatingTexts: MutableList<FloatingText> = ArrayList(12)
    val skidMarks: MutableList<SkidMark> = ArrayList(40)
    val sceneryProps: MutableList<SceneryProp> = ArrayList(GameConstants.SCENERY_COUNT_PER_SIDE * 2)

    private var nextId: Long = 1L
    private var nextWaveCooldown: Float = 0.55f
    private var nextCoinCooldown: Float = 0.85f
    private var lastOpenLane: Int = GameConstants.DEFAULT_LANE
    private var skidEmitAccum: Float = 0f
    private var exhaustEmitAccum: Float = 0f
    private var smokeEmitAccum: Float = 0f

    init {
        seedInitialScenery()
    }

    val speedNormalized: Float
        get() = ((speed - GameConstants.INITIAL_SPEED) /
            (GameConstants.MAX_SPEED - GameConstants.INITIAL_SPEED)).coerceIn(0f, 1f)

    val speedKmh: Int
        get() = (speed * GameConstants.SPEED_TO_KMH_FACTOR).toInt()

    fun startNewRace() {
        phase = GamePhase.PLAYING
        targetLane = GameConstants.DEFAULT_LANE
        playerLanePos = GameConstants.DEFAULT_LANE.toFloat()
        playerTiltDeg = 0f
        speed = GameConstants.INITIAL_SPEED
        elapsedPlayTime = 0f
        distanceScore = 0f
        bonusScore = 0
        score = 0
        coinsCollected = 0
        nearMisses = 0
        topSpeedKmh = speedKmh
        speedTier = 0
        screenShake = 0f
        flashAlpha = 0f
        crashTimer = 0f
        revBoost = 0.45f
        isPlayerVisible = true
        lastOpenLane = GameConstants.DEFAULT_LANE
        nextWaveCooldown = 0.65f
        nextCoinCooldown = 0.35f
        skidEmitAccum = 0f
        exhaustEmitAccum = 0f
        smokeEmitAccum = 0f

        trafficCars.clear()
        coins.clear()
        particles.clear()
        floatingTexts.clear()
        skidMarks.clear()
        if (sceneryProps.isEmpty()) {
            seedInitialScenery()
        }

        // Welcome line of coins in the starting lane so player feels rewarded immediately
        spawnCoinLine(lane = targetLane, count = 4, startY = 0.16f)
        onSoundEvent(GameSoundEvent.RaceStart)
    }

    fun returnToTitle() {
        phase = GamePhase.READY
        trafficCars.clear()
        coins.clear()
        particles.clear()
        floatingTexts.clear()
        skidMarks.clear()
        targetLane = GameConstants.DEFAULT_LANE
        playerLanePos = GameConstants.DEFAULT_LANE.toFloat()
        playerTiltDeg = 0f
        speed = GameConstants.INITIAL_SPEED
        screenShake = 0f
        flashAlpha = 0f
        isPlayerVisible = true
        revBoost = 0f
    }

    fun setPaused(paused: Boolean) {
        if (paused && phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
        } else if (!paused && phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun swipeLeft(): Boolean = changeLane(-1)
    fun swipeRight(): Boolean = changeLane(1)

    private fun changeLane(delta: Int): Boolean {
        if (phase != GamePhase.PLAYING) return false
        val newLane = (targetLane + delta).coerceIn(0, GameConstants.LANE_COUNT - 1)
        if (newLane == targetLane) return false
        targetLane = newLane
        revBoost = min(1f, revBoost + 0.38f)
        onSoundEvent(GameSoundEvent.LaneSwipe)
        return true
    }

    /**
     * Advances simulation by [rawDt] seconds.
     */
    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, GameConstants.MAX_DELTA_TIME_SEC)
        if (dt <= 0f) return

        animClock += dt
        screenShake = (screenShake - dt * 2.8f).coerceAtLeast(0f)
        flashAlpha = (flashAlpha - dt * 3.2f).coerceAtLeast(0f)
        revBoost = (revBoost - dt * 1.4f).coerceAtLeast(0f)

        when (phase) {
            GamePhase.READY -> {
                // Gentle rolling demo highway behind start overlay
                roadScroll = (roadScroll + dt * 0.42f) % 1000f
                updateScenery(dt, 0.42f)
            }
            GamePhase.PAUSED -> {
                // Freeze simulation cleanly
            }
            GamePhase.PLAYING -> {
                stepPlaying(dt)
            }
            GamePhase.CRASHING -> {
                stepCrashing(dt)
            }
            GamePhase.GAME_OVER -> {
                updateParticles(dt)
                updateFloatingTexts(dt)
                smokeEmitAccum += dt
                if (smokeEmitAccum >= 0.14f) {
                    smokeEmitAccum = 0f
                    spawnCrashSmoke()
                }
            }
        }
    }

    private fun stepPlaying(dt: Float) {
        elapsedPlayTime += dt

        // Slowly, smoothly increase speed
        val newSpeed = (speed + GameConstants.SPEED_RAMP_PER_SEC * dt)
            .coerceAtMost(GameConstants.MAX_SPEED)
        speed = newSpeed

        val currentKmh = speedKmh
        if (currentKmh > topSpeedKmh) topSpeedKmh = currentKmh

        val newTier = ((speed - GameConstants.INITIAL_SPEED) / 0.24f).toInt().coerceIn(0, 4)
        if (newTier > speedTier) {
            speedTier = newTier
            onSoundEvent(GameSoundEvent.SpeedUp)
            spawnFloatingText(
                text = "SPEED UP!",
                x = GameConstants.LANE_COUNT / 2f,
                y = 0.44f,
                isGold = false
            )
            flashAlpha = 0.18f
        }

        // Scroll road & scenery
        roadScroll = (roadScroll + speed * dt) % 1000f
        updateScenery(dt, speed)

        // Smooth springy lane glide & roll angle
        val prevLanePos = playerLanePos
        val diff = targetLane.toFloat() - playerLanePos
        val blend = 1f - exp(-GameConstants.LANE_CHANGE_STIFFNESS * dt)
        playerLanePos += diff * blend
        if (abs(diff) < 0.002f) playerLanePos = targetLane.toFloat()

        val lateralVelocity = (playerLanePos - prevLanePos) / dt
        val desiredTilt = (lateralVelocity / 6.5f).coerceIn(-1f, 1f) * GameConstants.MAX_CAR_TILT_DEGREES
        playerTiltDeg += (desiredTilt - playerTiltDeg) * (1f - exp(-18f * dt))

        // Tire skid marks during sharp swipes
        if (abs(lateralVelocity) > 1.8f) {
            skidEmitAccum += dt
            if (skidEmitAccum >= 0.022f) {
                skidEmitAccum = 0f
                val rearY = GameConstants.PLAYER_Y + GameConstants.PLAYER_HALF_HEIGHT * 0.72f
                skidMarks.add(SkidMark(playerLanePos + 0.5f - 0.18f, rearY, 0.34f))
                skidMarks.add(SkidMark(playerLanePos + 0.5f + 0.18f, rearY, 0.34f))
            }
        }
        updateSkidMarks(dt)

        // Exhaust spark pops at higher speed
        exhaustEmitAccum += dt
        val exhaustInterval = (0.09f - speedNormalized * 0.055f).coerceAtLeast(0.03f)
        if (exhaustEmitAccum >= exhaustInterval) {
            exhaustEmitAccum = 0f
            val tailX = playerLanePos + 0.5f
            val tailY = GameConstants.PLAYER_Y + GameConstants.PLAYER_HALF_HEIGHT * 0.96f
            val color = if (speedTier >= 2 || revBoost > 0.25f) {
                ParticleColor.TEAL_SPARK
            } else {
                ParticleColor.FIRE_ORANGE
            }
            particles.add(
                Particle(
                    x = tailX + (random.nextFloat() - 0.5f) * 0.16f,
                    y = tailY,
                    vx = (random.nextFloat() - 0.5f) * 0.22f,
                    vy = speed * 0.55f + 0.25f,
                    size = 0.014f + random.nextFloat() * 0.012f,
                    life = 0.22f,
                    maxLife = 0.22f,
                    colorType = color
                )
            )
        }

        // Update distance score
        distanceScore += speed * GameConstants.SCORE_PER_DISTANCE * dt
        score = distanceScore.toInt() + bonusScore

        // Spawn traffic waves & coins
        nextWaveCooldown -= dt
        if (nextWaveCooldown <= 0f) {
            spawnTrafficWave()
        }

        nextCoinCooldown -= dt
        if (nextCoinCooldown <= 0f) {
            spawnCoinPattern()
        }

        // Move traffic cars & check collisions / near misses
        val carIter = trafficCars.iterator()
        while (carIter.hasNext()) {
            val car = carIter.next()
            val carSpeed = (speed - car.type.relativeSpeed).coerceAtLeast(0.26f)
            car.y += carSpeed * dt

            if (checkCollision(car)) {
                triggerCrash(car)
                return
            }

            // Near-miss bonus when passing closely in an adjacent lane!
            if (!car.nearMissAwarded && car.y > GameConstants.PLAYER_Y + 0.02f) {
                val laneDist = abs(car.lane.toFloat() - playerLanePos)
                if (laneDist in 0.72f..1.38f) {
                    car.nearMissAwarded = true
                    nearMisses++
                    bonusScore += GameConstants.NEAR_MISS_BONUS
                    score = distanceScore.toInt() + bonusScore
                    screenShake = maxOf(screenShake, 0.12f)
                    onSoundEvent(GameSoundEvent.NearMiss)
                    spawnFloatingText(
                        text = "+${GameConstants.NEAR_MISS_BONUS} CLOSE!",
                        x = (playerLanePos + 0.5f).coerceIn(0.6f, 2.4f),
                        y = GameConstants.PLAYER_Y - 0.10f,
                        isGold = false
                    )
                } else {
                    car.nearMissAwarded = true
                }
            }

            if (car.y > 1.24f) {
                carIter.remove()
            }
        }

        // Move coins & check collection (with subtle magnetic pull)
        val coinIter = coins.iterator()
        val playerCenterX = playerLanePos + 0.5f
        while (coinIter.hasNext()) {
            val coin = coinIter.next()
            coin.y += speed * dt

            val coinX = coin.lane + 0.5f + coin.xOffset
            val dx = coinX - playerCenterX
            val dy = coin.y - GameConstants.PLAYER_Y

            // Gentle magnet assist if player is already in the right lane/zone
            if (abs(dx) < 0.65f && abs(dy) < GameConstants.COIN_MAGNET_DISTANCE) {
                coin.xOffset -= dx * (dt * 7.5f)
            }

            val finalDx = (coin.lane + 0.5f + coin.xOffset) - playerCenterX
            if (abs(finalDx) < 0.42f && abs(dy) < GameConstants.PLAYER_HALF_HEIGHT + GameConstants.COIN_RADIUS_Y) {
                coinsCollected++
                bonusScore += GameConstants.COIN_SCORE_VALUE
                score = distanceScore.toInt() + bonusScore
                spawnCoinBurst(coin.lane + 0.5f + coin.xOffset, coin.y)
                spawnFloatingText(
                    text = "+${GameConstants.COIN_SCORE_VALUE}",
                    x = coin.lane + 0.5f + coin.xOffset,
                    y = coin.y - 0.03f,
                    isGold = true
                )
                onSoundEvent(GameSoundEvent.CoinPickup)
                coinIter.remove()
                continue
            }

            if (coin.y > 1.15f) {
                coinIter.remove()
            }
        }

        updateParticles(dt)
        updateFloatingTexts(dt)
    }

    private fun stepCrashing(dt: Float) {
        crashTimer += dt
        val decelSpeed = (speed * (1f - dt * 2.5f)).coerceAtLeast(0f)
        speed = decelSpeed
        roadScroll = (roadScroll + speed * dt) % 1000f
        updateScenery(dt, speed)
        updateSkidMarks(dt)
        updateParticles(dt)
        updateFloatingTexts(dt)

        smokeEmitAccum += dt
        if (smokeEmitAccum >= 0.09f) {
            smokeEmitAccum = 0f
            spawnCrashSmoke()
        }

        if (crashTimer >= GameConstants.CRASH_REVEAL_DELAY_SEC) {
            phase = GamePhase.GAME_OVER
        }
    }

    private fun checkCollision(car: TrafficCar): Boolean {
        val playerX = playerLanePos + 0.5f
        val carX = car.lane + 0.5f
        val playerHalfW = GameConstants.PLAYER_HALF_WIDTH_LANES * GameConstants.HITBOX_FORGIVENESS_X
        val carHalfW = GameConstants.PLAYER_HALF_WIDTH_LANES * car.type.widthFactor * GameConstants.HITBOX_FORGIVENESS_X

        val playerHalfH = GameConstants.PLAYER_HALF_HEIGHT * GameConstants.HITBOX_FORGIVENESS_Y
        val carHalfH = GameConstants.PLAYER_HALF_HEIGHT * car.type.heightFactor * GameConstants.HITBOX_FORGIVENESS_Y

        return abs(playerX - carX) < (playerHalfW + carHalfW) &&
            abs(GameConstants.PLAYER_Y - car.y) < (playerHalfH + carHalfH)
    }

    private fun triggerCrash(hitCar: TrafficCar) {
        phase = GamePhase.CRASHING
        crashTimer = 0f
        screenShake = 1.0f
        flashAlpha = 0.65f
        onSoundEvent(GameSoundEvent.Crash)

        val impactX = (playerLanePos + 0.5f + hitCar.lane + 0.5f) * 0.5f
        val impactY = (GameConstants.PLAYER_Y + hitCar.y) * 0.5f

        // Shockwave ring
        particles.add(
            Particle(
                x = impactX,
                y = impactY,
                vx = 0f,
                vy = 0f,
                size = 0.05f,
                life = 0.50f,
                maxLife = 0.50f,
                colorType = ParticleColor.SPARK_YELLOW,
                isRing = true
            )
        )

        // Fire, sparks & red car debris burst
        repeat(32) { i ->
            val angle = (i.toFloat() / 32f) * Math.PI.toFloat() * 2f + random.nextFloat() * 0.35f
            val mag = 0.45f + random.nextFloat() * 1.45f
            val cType = when (i % 4) {
                0 -> ParticleColor.FIRE_ORANGE
                1 -> ParticleColor.SPARK_YELLOW
                2 -> ParticleColor.FIRE_RED
                else -> ParticleColor.DEBRIS_RED
            }
            particles.add(
                Particle(
                    x = impactX,
                    y = impactY,
                    vx = kotlin.math.cos(angle) * mag * 1.4f,
                    vy = kotlin.math.sin(angle) * mag * 0.65f,
                    size = 0.020f + random.nextFloat() * 0.026f,
                    life = 0.45f + random.nextFloat() * 0.45f,
                    maxLife = 0.9f,
                    colorType = cType
                )
            )
        }
        repeat(10) {
            spawnCrashSmoke()
        }
    }

    private fun spawnCrashSmoke() {
        val baseX = playerLanePos + 0.5f + (random.nextFloat() - 0.5f) * 0.35f
        val baseY = GameConstants.PLAYER_Y - 0.03f + (random.nextFloat() - 0.5f) * 0.04f
        particles.add(
            Particle(
                x = baseX,
                y = baseY,
                vx = (random.nextFloat() - 0.5f) * 0.18f,
                vy = -0.10f - random.nextFloat() * 0.14f,
                size = 0.035f + random.nextFloat() * 0.032f,
                life = 0.85f,
                maxLife = 0.85f,
                colorType = ParticleColor.SMOKE
            )
        )
    }

    private fun spawnCoinBurst(x: Float, y: Float) {
        repeat(10) { i ->
            val angle = (i / 10f) * Math.PI.toFloat() * 2f + random.nextFloat() * 0.4f
            val spd = 0.35f + random.nextFloat() * 0.55f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = kotlin.math.cos(angle) * spd * 1.2f,
                    vy = kotlin.math.sin(angle) * spd * 0.45f,
                    size = 0.015f + random.nextFloat() * 0.012f,
                    life = 0.38f,
                    maxLife = 0.38f,
                    colorType = if (i % 2 == 0) ParticleColor.GOLD else ParticleColor.SPARK_YELLOW
                )
            )
        }
    }

    private fun spawnFloatingText(text: String, x: Float, y: Float, isGold: Boolean) {
        floatingTexts.add(
            FloatingText(
                id = nextId++,
                text = text,
                x = x,
                y = y,
                life = 0.85f,
                maxLife = 0.85f,
                isGold = isGold
            )
        )
    }

    private fun spawnTrafficWave() {
        val normSpeed = speedNormalized
        val gap = GameConstants.MIN_WAVE_GAP_BASE -
            (GameConstants.MIN_WAVE_GAP_BASE - GameConstants.MIN_WAVE_GAP_FAST) * normSpeed

        // Choose whether to spawn 1 or 2 cars; NEVER block all 3 lanes!
        val twoCarChance = 0.34f + normSpeed * 0.46f
        val carCount = if (random.nextFloat() < twoCarChance) 2 else 1

        // Always keep at least one guaranteed open lane reachable from lastOpenLane
        val reachableOpenLanes = (0 until GameConstants.LANE_COUNT).filter {
            abs(it - lastOpenLane) <= 1
        }
        val guaranteedOpenLane = reachableOpenLanes[random.nextInt(reachableOpenLanes.size)]
        lastOpenLane = guaranteedOpenLane

        val blockedCandidates = (0 until GameConstants.LANE_COUNT)
            .filter { it != guaranteedOpenLane }
            .shuffled(random)

        val chosenLanes = blockedCandidates.take(carCount)
        val types = TrafficCarType.entries
        for (idx in chosenLanes.indices) {
            val lane = chosenLanes[idx]
            val type = types[random.nextInt(types.size)]
            val staggerY = -0.14f - idx * (0.04f + random.nextFloat() * 0.08f)
            if (isLaneClearForSpawn(lane, staggerY, 0.28f)) {
                trafficCars.add(
                    TrafficCar(
                        id = nextId++,
                        lane = lane,
                        y = staggerY,
                        type = type
                    )
                )
            }
        }

        // Convert vertical gap into time until next wave
        val baseInterval = (gap / speed.coerceAtLeast(0.45f)) * (1.25f + random.nextFloat() * 0.42f)
        nextWaveCooldown = baseInterval.coerceIn(0.42f, 1.35f)
    }

    private fun spawnCoinPattern() {
        // Favor placing coins inside safe open lanes!
        val preferredLane = if (random.nextFloat() < 0.7f) lastOpenLane else random.nextInt(GameConstants.LANE_COUNT)
        val count = 2 + random.nextInt(3)
        if (isLaneClearForCoin(preferredLane, -0.08f)) {
            spawnCoinLine(preferredLane, count, startY = -0.08f)
        }
        nextCoinCooldown = 1.4f + random.nextFloat() * 1.15f
    }

    private fun spawnCoinLine(lane: Int, count: Int, startY: Float) {
        val spacing = 0.072f
        for (i in 0 until count) {
            val y = startY - i * spacing
            if (isLaneClearForCoin(lane, y)) {
                coins.add(
                    Coin(
                        id = nextId++,
                        lane = lane,
                        y = y,
                        phaseOffset = i * 0.45f
                    )
                )
            }
        }
    }

    private fun isLaneClearForSpawn(lane: Int, y: Float, minDist: Float): Boolean {
        return trafficCars.none { it.lane == lane && abs(it.y - y) < minDist }
    }

    private fun isLaneClearForCoin(lane: Int, y: Float): Boolean {
        return trafficCars.none { it.lane == lane && abs(it.y - y) < 0.13f }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            if (p.isRing) {
                p.size += dt * 0.95f
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                if (p.colorType == ParticleColor.SMOKE) {
                    p.size += dt * 0.06f
                }
            }
        }
    }

    private fun updateFloatingTexts(dt: Float) {
        val iter = floatingTexts.iterator()
        while (iter.hasNext()) {
            val ft = iter.next()
            ft.life -= dt
            ft.y -= dt * 0.14f
            if (ft.life <= 0f) iter.remove()
        }
    }

    private fun updateSkidMarks(dt: Float) {
        val iter = skidMarks.iterator()
        while (iter.hasNext()) {
            val mark = iter.next()
            mark.y += speed * dt
            mark.alpha -= dt * 0.55f
            if (mark.alpha <= 0f || mark.y > 1.15f) iter.remove()
        }
    }

    private fun seedInitialScenery() {
        sceneryProps.clear()
        val spacing = 1.24f / GameConstants.SCENERY_COUNT_PER_SIDE
        for (side in listOf(-1, 1)) {
            for (i in 0 until GameConstants.SCENERY_COUNT_PER_SIDE) {
                val y = -0.14f + i * spacing + random.nextFloat() * 0.04f
                sceneryProps.add(
                    SceneryProp(
                        id = nextId++,
                        side = side,
                        y = y,
                        type = pickSceneryType(i),
                        depthOffset = 0.25f + random.nextFloat() * 0.55f
                    )
                )
            }
        }
    }

    private fun updateScenery(dt: Float, currentSpeed: Float) {
        for (i in sceneryProps.indices) {
            val prop = sceneryProps[i]
            prop.y += currentSpeed * dt
            if (prop.y > 1.14f) {
                prop.y -= 1.28f
            }
        }
    }

    private fun pickSceneryType(index: Int): SceneryType {
        return when (index % 5) {
            0, 2 -> SceneryType.PALM_TREE
            1 -> SceneryType.STREET_LAMP
            3 -> SceneryType.BUSH_CLUSTER
            else -> SceneryType.BILLBOARD
        }
    }

    fun getCoinSpinScale(coin: Coin): Float {
        return (sin(animClock * 6.5f + coin.phaseOffset) * 0.35f + 0.65f).coerceIn(0.24f, 1.0f)
    }
}

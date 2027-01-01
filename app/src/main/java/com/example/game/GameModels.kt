package com.example.game

import androidx.compose.runtime.Immutable

enum class GamePhase {
    READY,
    PLAYING,
    PAUSED,
    CRASHING,
    GAME_OVER
}

enum class TrafficCarType(
    val heightFactor: Float,
    val widthFactor: Float,
    val relativeSpeed: Float
) {
    TAXI(heightFactor = 1.00f, widthFactor = 0.94f, relativeSpeed = 0.18f),
    HATCHBACK(heightFactor = 0.88f, widthFactor = 0.90f, relativeSpeed = 0.22f),
    VAN(heightFactor = 1.24f, widthFactor = 0.98f, relativeSpeed = 0.11f),
    SEDAN(heightFactor = 1.04f, widthFactor = 0.93f, relativeSpeed = 0.19f),
    COUPE(heightFactor = 0.96f, widthFactor = 0.95f, relativeSpeed = 0.25f),
    MUSCLE(heightFactor = 1.02f, widthFactor = 0.96f, relativeSpeed = 0.24f)
}

enum class SceneryType {
    PALM_TREE,
    BUSH_CLUSTER,
    STREET_LAMP,
    BILLBOARD
}

data class TrafficCar(
    val id: Long,
    val lane: Int,
    var y: Float,
    val type: TrafficCarType,
    var nearMissAwarded: Boolean = false
)

data class Coin(
    val id: Long,
    val lane: Int,
    var y: Float,
    var xOffset: Float = 0f,
    var phaseOffset: Float = 0f
)

data class Particle(
    var x: Float,          // Normalized lane coordinate (0..3)
    var y: Float,          // Normalized screen height (0..1)
    var vx: Float,
    var vy: Float,
    var size: Float,
    var life: Float,
    var maxLife: Float,
    val colorType: ParticleColor,
    val isRing: Boolean = false
)

enum class ParticleColor {
    GOLD,
    SPARK_YELLOW,
    FIRE_ORANGE,
    FIRE_RED,
    SMOKE,
    DEBRIS_RED,
    TEAL_SPARK
}

data class FloatingText(
    val id: Long,
    val text: String,
    var x: Float,
    var y: Float,
    var life: Float,
    val maxLife: Float,
    val isGold: Boolean
)

data class SkidMark(
    val x: Float,
    var y: Float,
    var alpha: Float
)

data class SceneryProp(
    val id: Long,
    val side: Int,         // -1 left, +1 right
    var y: Float,
    val type: SceneryType,
    val depthOffset: Float // 0..1 outward from road edge
)

@Immutable
data class GameUiState(
    val phase: GamePhase = GamePhase.READY,
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewBest: Boolean = false,
    val coins: Int = 0,
    val speedKmh: Int = 95,
    val topSpeedKmh: Int = 95,
    val nearMisses: Int = 0,
    val speedTier: Int = 0,
    val soundEnabled: Boolean = true
)

sealed interface GameSoundEvent {
    data object CoinPickup : GameSoundEvent
    data object LaneSwipe : GameSoundEvent
    data object NearMiss : GameSoundEvent
    data object SpeedUp : GameSoundEvent
    data object Crash : GameSoundEvent
    data object RaceStart : GameSoundEvent
}

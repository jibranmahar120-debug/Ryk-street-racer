package com.example.game

object GameConstants {
    const val LANE_COUNT = 3
    const val DEFAULT_LANE = 1

    // Normalized vertical coordinate system (0.0 = top of screen, 1.0 = bottom of screen)
    const val PLAYER_Y = 0.78f
    const val PLAYER_HALF_WIDTH_LANES = 0.25f   // Half width in lane-width units
    const val PLAYER_HALF_HEIGHT = 0.062f       // Half height in normalized screen height

    // Forgiving hitbox shrinks for fun, fair arcade near-misses
    const val HITBOX_FORGIVENESS_X = 0.80f
    const val HITBOX_FORGIVENESS_Y = 0.78f
    const val NEAR_MISS_MARGIN_Y = 0.055f

    // Speed is measured in normalized screen-heights per second
    const val INITIAL_SPEED = 0.56f             // Feels brisk and welcoming (~95 KM/H)
    const val MAX_SPEED = 1.52f                 // Exciting top speed (~260 KM/H)
    const val SPEED_RAMP_PER_SEC = 0.0155f      // Gentle, steady ramp over ~60s
    const val SPEED_TO_KMH_FACTOR = 170f

    // Steering responsiveness
    const val LANE_CHANGE_STIFFNESS = 16.5f
    const val MAX_CAR_TILT_DEGREES = 14f

    // Spawning & scoring
    const val SCORE_PER_DISTANCE = 18f
    const val COIN_SCORE_VALUE = 15
    const val NEAR_MISS_BONUS = 25
    const val COIN_RADIUS_Y = 0.028f
    const val COIN_MAGNET_DISTANCE = 0.11f

    // Minimum gap factor between consecutive traffic waves so the road stays solvable
    const val MIN_WAVE_GAP_BASE = 0.34f
    const val MIN_WAVE_GAP_FAST = 0.28f

    // Crash sequence delay before showing Game Over card
    const val CRASH_REVEAL_DELAY_SEC = 0.72f
    const val MAX_DELTA_TIME_SEC = 0.05f

    // Roadside scenery spacing
    const val SCENERY_COUNT_PER_SIDE = 9
    const val PREFS_NAME = "ryk_street_racer_prefs"
    const val KEY_BEST_SCORE = "best_score"
    const val KEY_SOUND_ENABLED = "sound_enabled"
}

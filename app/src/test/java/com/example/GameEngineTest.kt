package com.example

import com.example.game.Coin
import com.example.game.GameConstants
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.TrafficCar
import com.example.game.TrafficCarType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    @Test
    fun laneSwitching_staysWithinThreeLanes() {
        val engine = GameEngine(random = Random(7))
        engine.startNewRace()
        assertEquals(1, engine.targetLane)

        assertTrue(engine.swipeLeft())
        assertEquals(0, engine.targetLane)
        // Cannot go past lane 0
        assertEquals(false, engine.swipeLeft())
        assertEquals(0, engine.targetLane)

        assertTrue(engine.swipeRight())
        assertTrue(engine.swipeRight())
        assertEquals(2, engine.targetLane)
        // Cannot go past lane 2
        assertEquals(false, engine.swipeRight())
        assertEquals(2, engine.targetLane)
    }

    @Test
    fun speedIncreasesSlowlyOverTime() {
        val engine = GameEngine(random = Random(12))
        engine.startNewRace()
        val startSpeed = engine.speed
        repeat(60) {
            engine.update(1f / 30f)
            if (engine.phase != GamePhase.PLAYING) return@repeat
        }
        assertTrue(
            "Expected speed to ramp up gently from $startSpeed but got ${engine.speed}",
            engine.speed > startSpeed
        )
    }

    @Test
    fun coinPickup_incrementsCoinsAndScore() {
        val engine = GameEngine(random = Random(3))
        engine.startNewRace()
        engine.coins.clear()
        engine.coins.add(Coin(id = 99L, lane = engine.targetLane, y = GameConstants.PLAYER_Y))
        engine.update(1f / 60f)

        assertEquals(1, engine.coinsCollected)
        assertTrue(engine.score >= GameConstants.COIN_SCORE_VALUE)
    }

    @Test
    fun collision_triggersCrashThenGameOver() {
        val engine = GameEngine(random = Random(5))
        engine.startNewRace()
        engine.trafficCars.clear()
        engine.trafficCars.add(
            TrafficCar(
                id = 77L,
                lane = engine.targetLane,
                y = GameConstants.PLAYER_Y,
                type = TrafficCarType.SEDAN
            )
        )
        engine.update(1f / 60f)
        assertEquals(GamePhase.CRASHING, engine.phase)

        repeat(40) {
            engine.update(1f / 30f)
        }
        assertEquals(GamePhase.GAME_OVER, engine.phase)
    }
}

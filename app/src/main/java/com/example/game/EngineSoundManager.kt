package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural real-time car engine & arcade SFX synthesizer using AudioTrack.
 * Generates a warm multi-harmonic exhaust purr that rises smoothly in pitch with speed,
 * plus crisp layered coin, lane-swipe, near-miss, speed-up, start-rev, and crash sounds.
 */
class EngineSoundManager {
    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    private var audioThread: Thread? = null

    @Volatile
    private var isRunning = false

    @Volatile
    private var isMuted = false

    @Volatile
    private var engineActive = false

    @Volatile
    private var targetSpeedNorm = 0f

    @Volatile
    private var targetRevBoost = 0f

    private val sfxLock = Any()
    private val activeSfx = ArrayList<ActiveSfx>(8)

    private class ActiveSfx(
        val type: SfxType,
        var elapsedSec: Float = 0f,
        val durationSec: Float
    )

    private enum class SfxType {
        COIN,
        SWIPE,
        NEAR_MISS,
        SPEED_UP,
        START_REV,
        CRASH
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
    }

    fun updateTelemetry(engineRunning: Boolean, speedNorm: Float, revBoost: Float) {
        this.engineActive = engineRunning
        this.targetSpeedNorm = speedNorm.coerceIn(0f, 1f)
        this.targetRevBoost = revBoost.coerceIn(0f, 1f)
    }

    fun playEvent(event: GameSoundEvent) {
        if (isMuted) return
        val sfx = when (event) {
            GameSoundEvent.CoinPickup -> ActiveSfx(SfxType.COIN, durationSec = 0.20f)
            GameSoundEvent.LaneSwipe -> ActiveSfx(SfxType.SWIPE, durationSec = 0.11f)
            GameSoundEvent.NearMiss -> ActiveSfx(SfxType.NEAR_MISS, durationSec = 0.28f)
            GameSoundEvent.SpeedUp -> ActiveSfx(SfxType.SPEED_UP, durationSec = 0.42f)
            GameSoundEvent.RaceStart -> ActiveSfx(SfxType.START_REV, durationSec = 0.55f)
            GameSoundEvent.Crash -> ActiveSfx(SfxType.CRASH, durationSec = 0.68f)
        }
        synchronized(sfxLock) {
            if (activeSfx.size > 10) {
                activeSfx.removeAt(0)
            }
            activeSfx.add(sfx)
        }
    }

    fun startAudioLoop() {
        if (isRunning) return
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            return
        }

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            return
        }

        audioTrack = track
        isRunning = true

        audioThread = Thread({
            val chunkSize = 512
            val buffer = ShortArray(chunkSize)
            val twoPiOverSr = (2.0 * PI) / sampleRate
            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0
            var smoothRpm = 0f
            var engineGain = 0f
            var lastNoise = 0f
            val rng = Random(42)

            runCatching { track.play() }

            while (isRunning) {
                val muted = isMuted
                val desiredGain = if (!muted && engineActive) 1f else 0f
                val desiredRpm = (targetSpeedNorm * 0.78f + targetRevBoost * 0.28f).coerceIn(0f, 1.1f)
                val dtPerSample = 1f / sampleRate

                for (i in 0 until chunkSize) {
                    smoothRpm += (desiredRpm - smoothRpm) * 0.0022f
                    engineGain += (desiredGain - engineGain) * 0.0035f

                    var sample = 0f

                    // Synthesized multi-harmonic sporty engine purr + subtle exhaust grit
                    if (engineGain > 0.002f) {
                        val baseHz = 56.0 + smoothRpm * 145.0
                        phase1 += baseHz * twoPiOverSr
                        phase2 += (baseHz * 2.01) * twoPiOverSr
                        phase3 += (baseHz * 3.0) * twoPiOverSr

                        val w1 = sin(phase1).toFloat()
                        val w2 = sin(phase2).toFloat()
                        val w3 = sin(phase3).toFloat()
                        val rumbleLfo = (0.82f + 0.18f * sin(phase1 * 0.25).toFloat())

                        // Light soft-clipped sawtooth character for warm arcade engine tone
                        val rawEngine = (w1 * 0.50f + w2 * 0.30f + w3 * 0.16f) * rumbleLfo
                        val white = rng.nextFloat() * 2f - 1f
                        lastNoise = lastNoise * 0.90f + white * 0.10f
                        val roadHum = lastNoise * (0.06f + smoothRpm * 0.08f)

                        sample += (rawEngine * 0.24f + roadHum) * engineGain
                    }

                    // Mix active one-shot arcade SFX
                    if (!muted) {
                        synchronized(sfxLock) {
                            val iter = activeSfx.iterator()
                            while (iter.hasNext()) {
                                val sfx = iter.next()
                                val t = sfx.elapsedSec
                                val p = (t / sfx.durationSec).coerceIn(0f, 1f)
                                val sfxVal = synthesizeSfx(sfx.type, t, p, rng)
                                sample += sfxVal
                                sfx.elapsedSec += dtPerSample
                                if (sfx.elapsedSec >= sfx.durationSec) {
                                    iter.remove()
                                }
                            }
                        }
                    } else {
                        synchronized(sfxLock) {
                            activeSfx.clear()
                        }
                    }

                    // Gentle soft limiter to prevent clipping
                    val clamped = sample.coerceIn(-0.92f, 0.92f)
                    buffer[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }

                // Prevent unbounded phase drift
                if (phase1 > 1e5) phase1 %= (2.0 * PI)
                if (phase2 > 1e5) phase2 %= (2.0 * PI)
                if (phase3 > 1e5) phase3 %= (2.0 * PI)

                val written = runCatching { track.write(buffer, 0, chunkSize) }.getOrDefault(-1)
                if (written < 0) {
                    break
                }
            }
        }, "RykEngineAudio").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY - 2
            start()
        }
    }

    private fun synthesizeSfx(type: SfxType, t: Float, p: Float, rng: Random): Float {
        return when (type) {
            SfxType.COIN -> {
                // Bright two-note arcade coin ping (E6 -> B6)
                val freq = if (p < 0.36f) 1046.5f else 1568.0f
                val env = (1f - p) * (1f - p * 0.4f)
                sin(2.0 * PI * freq * t).toFloat() * env * 0.32f
            }
            SfxType.SWIPE -> {
                // Quick rubber tire chirp + airy whoosh
                val freq = 320f - p * 120f
                val env = sin(p * PI.toFloat())
                val noise = (rng.nextFloat() * 2f - 1f) * 0.14f
                (sin(2.0 * PI * freq * t).toFloat() * 0.14f + noise) * env
            }
            SfxType.NEAR_MISS -> {
                // Rising-falling Doppler whoosh
                val freq = 260f + sin(p * PI.toFloat()) * 420f
                val env = sin(p * PI.toFloat())
                val noise = (rng.nextFloat() * 2f - 1f) * 0.12f
                (sin(2.0 * PI * freq * t).toFloat() * 0.18f + noise) * env
            }
            SfxType.SPEED_UP -> {
                // Punchy major triad arcade chime
                val freq = when {
                    p < 0.33f -> 523.25f
                    p < 0.66f -> 659.25f
                    else -> 783.99f
                }
                val env = (1f - p) * 0.85f
                sin(2.0 * PI * freq * t).toFloat() * env * 0.25f
            }
            SfxType.START_REV -> {
                // Exciting sport engine launch rev
                val freq = 95f + sin(p * PI.toFloat()) * 175f
                val env = sin(p * PI.toFloat())
                val tone = sin(2.0 * PI * freq * t).toFloat() * 0.6f +
                    sin(2.0 * PI * freq * 2.0 * t).toFloat() * 0.3f
                tone * env * 0.28f
            }
            SfxType.CRASH -> {
                // Low boom thump + metallic crunch noise
                val boomFreq = 115f * (1f - p * 0.72f)
                val boom = sin(2.0 * PI * boomFreq * t).toFloat() * (1f - p) * 0.55f
                val crunch = (rng.nextFloat() * 2f - 1f) * (1f - p) * (1f - p) * 0.52f
                (boom + crunch).coerceIn(-0.85f, 0.85f)
            }
        }
    }

    fun pauseAudioLoop() {
        engineActive = false
        isRunning = false
        audioThread?.let { thread ->
            runCatching { thread.join(250L) }
        }
        audioThread = null
        audioTrack?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
        audioTrack = null
    }

    fun release() {
        pauseAudioLoop()
    }
}

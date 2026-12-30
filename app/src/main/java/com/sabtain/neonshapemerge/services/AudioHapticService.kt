package com.sabtain.neonshapemerge.services

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class AudioHapticService(
    context: Context,
    private val storage: StorageService,
    private val scope: CoroutineScope
) {
    var isMuted: Boolean = storage.getBool("neon_muted", false)
        private set

    private val sampleRate = 22050
    private val scale = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5, 1174.66, 1318.51, 1567.98)
    private var lastCollisionMs = 0L
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        storage.setBool("neon_muted", isMuted)
        return isMuted
    }

    private fun vibrate(ms: Long, amplitude: Int) {
        if (isMuted) return
        try {
            vibrator?.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
        } catch (_: Exception) {
        }
    }

    private fun playTone(
        triangle: Boolean,
        freqStart: Double,
        freqEnd: Double,
        durationSec: Double,
        gain: Float,
        delayMs: Long = 0L
    ) {
        if (isMuted) return
        scope.launch(Dispatchers.Default) {
            if (delayMs > 0L) delay(delayMs)
            val count = max(1, (sampleRate * durationSec).toInt())
            val samples = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = max(24.0, freqStart * (max(24.0, freqEnd) / max(24.0, freqStart)).pow(t))
                phase += 2.0 * PI * freq / sampleRate
                val wave = if (triangle) (2.0 / PI) * asin(sin(phase)) else sin(phase)
                val attack = min(1.0, (i.toDouble() / sampleRate) / 0.005)
                val decay = 0.001.pow(t)
                samples[i] = (wave * attack * decay * gain * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            try {
                val track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                delay((durationSec * 1000).toLong() + 40L)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun playDrop(level: Int) {
        if (isMuted) return
        vibrate(14, 60)
        val f = 350.0 - level * 18.0
        playTone(true, f, f * 0.46, 0.10, 0.32f)
    }

    fun playSwap() {
        if (isMuted) return
        vibrate(12, 50)
        playTone(false, 420.0, 680.0, 0.08, 0.28f)
    }

    fun playCollision(speed: Float, level: Int) {
        if (isMuted || speed < 85f) return
        val now = System.currentTimeMillis()
        if (now - lastCollisionMs < 55L) return
        lastCollisionMs = now
        vibrate(if (speed > 420f) 20 else 10, if (speed > 420f) 110 else 55)
        val norm = ((speed - 75f) / 580f).coerceIn(0f, 1f)
        val base = max(180.0, 760.0 - level * 54.0) * (0.94 + Random.nextDouble() * 0.12)
        playTone(false, base, base * 0.88, 0.06, 0.10f + norm * 0.28f)
    }

    fun playMerge(level: Int, combo: Int) {
        if (isMuted) return
        vibrate(if (level >= 5 || combo >= 3) 34 else 22, if (level >= 5 || combo >= 3) 180 else 120)
        val idx = (combo - 1).coerceIn(0, scale.lastIndex)
        val pitch = scale[idx] * (1.0 - min(level, 9) * 0.025)
        playTone(false, pitch, pitch * 1.02, 0.24, 0.42f)
        playTone(true, pitch * 1.5, pitch * 1.51, 0.18, 0.22f, 15L)
        if (level >= 4) {
            playTone(false, 132.0 - min(level, 9) * 5.0, 42.0, 0.24, 0.42f)
        }
    }

    fun playSupernova() {
        if (isMuted) return
        vibrate(120, 255)
        playTone(false, 523.25, 523.25, 0.65, 0.40f)
        playTone(true, 659.25, 659.25, 0.65, 0.32f, 30L)
        playTone(false, 1046.5, 1046.5, 0.70, 0.36f, 60L)
        playTone(false, 110.0, 32.0, 0.60, 0.50f)
    }

    fun playGameOver() {
        if (isMuted) return
        vibrate(80, 200)
        val notes = doubleArrayOf(440.0, 392.0, 329.63, 220.0)
        notes.forEachIndexed { i, n ->
            playTone(true, n, n * 0.96, 0.22, 0.32f, i * 110L)
        }
    }
}

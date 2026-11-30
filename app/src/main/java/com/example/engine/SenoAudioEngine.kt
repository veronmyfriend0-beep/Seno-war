package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.WeaponCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural PCM Audio Synthesizer for SENO combat & UI feedback.
 * Zero external copyrighted audio files required.
 */
class SenoAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true

    private val sampleRate = 22050

    fun playWeaponFire(category: WeaponCategory) {
        if (!sfxEnabled) return
        when (category) {
            WeaponCategory.SNIPER -> playToneBurst(durationMs = 150, startFreq = 420f, endFreq = 75f, noiseMix = 0.7f)
            WeaponCategory.SHOTGUN -> playToneBurst(durationMs = 170, startFreq = 260f, endFreq = 60f, noiseMix = 0.85f)
            WeaponCategory.SMG -> playToneBurst(durationMs = 55, startFreq = 580f, endFreq = 190f, noiseMix = 0.45f)
            WeaponCategory.EXPLOSIVE -> playToneBurst(durationMs = 220, startFreq = 200f, endFreq = 45f, noiseMix = 0.75f)
            WeaponCategory.MELEE -> playToneBurst(durationMs = 95, startFreq = 680f, endFreq = 220f, noiseMix = 0.25f)
            else -> playToneBurst(durationMs = 85, startFreq = 490f, endFreq = 140f, noiseMix = 0.55f)
        }
    }

    fun playReload() {
        if (!sfxEnabled) return
        playToneBurst(durationMs = 70, startFreq = 720f, endFreq = 980f, noiseMix = 0.15f)
    }

    fun playJump() {
        if (!sfxEnabled) return
        playToneBurst(durationMs = 90, startFreq = 240f, endFreq = 520f, noiseMix = 0.05f)
    }

    fun playHitMarker(crit: Boolean) {
        if (!sfxEnabled) return
        playToneBurst(
            durationMs = if (crit) 110 else 65,
            startFreq = if (crit) 1150f else 820f,
            endFreq = if (crit) 1520f else 920f,
            noiseMix = 0.1f
        )
    }

    fun playExplosion() {
        if (!sfxEnabled) return
        playToneBurst(durationMs = 340, startFreq = 140f, endFreq = 32f, noiseMix = 0.92f)
    }

    fun playPickupCoin() {
        if (!sfxEnabled) return
        playToneBurst(durationMs = 110, startFreq = 880f, endFreq = 1320f, noiseMix = 0.0f)
    }

    fun playVictory() {
        if (!sfxEnabled) return
        scope.launch {
            listOf(523f, 659f, 784f, 1046f).forEach { freq ->
                playBlockingTone(95, freq, freq * 1.03f, 0f)
            }
        }
    }

    fun playDefeat() {
        if (!sfxEnabled) return
        playToneBurst(durationMs = 320, startFreq = 320f, endFreq = 110f, noiseMix = 0.1f)
    }

    fun playHurt() {
        if (!sfxEnabled) return
        playToneBurst(durationMs = 115, startFreq = 210f, endFreq = 95f, noiseMix = 0.35f)
    }

    fun playUiClick() {
        if (!sfxEnabled) return
        playToneBurst(durationMs = 35, startFreq = 760f, endFreq = 980f, noiseMix = 0.0f)
    }

    fun release() {
        scope.cancel()
    }

    private fun playToneBurst(durationMs: Int, startFreq: Float, endFreq: Float, noiseMix: Float) {
        scope.launch {
            playBlockingTone(durationMs, startFreq, endFreq, noiseMix)
        }
    }

    private fun playBlockingTone(durationMs: Int, startFreq: Float, endFreq: Float, noiseMix: Float) {
        try {
            val count = (sampleRate * durationMs / 1000).coerceAtLeast(256)
            val buffer = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val freq = startFreq + (endFreq - startFreq) * t
                phase += 2.0 * PI * freq / sampleRate
                val env = exp((-4.5f * t).toDouble()).toFloat()
                val tone = sin(phase).toFloat()
                val noise = (Random.nextFloat() * 2f - 1f)
                val sample = ((tone * (1f - noiseMix) + noise * noiseMix) * env * 0.42f * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }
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
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 25L)
            track.release()
        } catch (_: Exception) {
            // Audio device unavailable on headless test environment
        }
    }
}

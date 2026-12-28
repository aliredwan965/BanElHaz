package com.bankelhazz.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, zero-asset synthesized luxury tabletop sound effects for Bank El-Hazz.
 */
class SoundManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    var enabled: Boolean = true

    fun playDiceRoll() {
        if (!enabled) return
        scope.launch {
            playTone(320.0, 45, 0.25)
            Thread.sleep(35)
            playTone(460.0, 45, 0.25)
            Thread.sleep(35)
            playTone(580.0, 60, 0.30)
        }
    }

    fun playStep() {
        if (!enabled) return
        scope.launch { playTone(520.0, 35, 0.16) }
    }

    fun playCoin() {
        if (!enabled) return
        scope.launch {
            playTone(880.0, 65, 0.28)
            Thread.sleep(45)
            playTone(1174.66, 110, 0.30)
        }
    }

    fun playBuild() {
        if (!enabled) return
        scope.launch {
            playTone(440.0, 60, 0.26)
            Thread.sleep(40)
            playTone(659.25, 70, 0.28)
            Thread.sleep(40)
            playTone(880.0, 110, 0.30)
        }
    }

    fun playCard() {
        if (!enabled) return
        scope.launch {
            playTone(620.0, 50, 0.22)
            Thread.sleep(30)
            playTone(740.0, 75, 0.24)
        }
    }

    fun playPenalty() {
        if (!enabled) return
        scope.launch {
            playTone(310.0, 90, 0.28)
            Thread.sleep(50)
            playTone(220.0, 140, 0.30)
        }
    }

    fun playVictory() {
        if (!enabled) return
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50)
            notes.forEach { freq ->
                playTone(freq, 110, 0.32)
                Thread.sleep(80)
            }
        }
    }

    private fun playTone(freqHz: Double, durationMs: Int, volume: Double) {
        runCatching {
            val sampleRate = 22050
            val numSamples = (durationMs * sampleRate) / 1000
            val buffer = ShortArray(numSamples)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val envelope = exp(-4.5 * i.toDouble() / numSamples)
                val sample = sin(2.0 * PI * freqHz * t) * envelope * volume
                buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(buffer.size * 2)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
            track.stop()
            track.release()
        }
    }
}

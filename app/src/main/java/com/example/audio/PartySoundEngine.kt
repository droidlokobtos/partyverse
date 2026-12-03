package com.example.audio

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

object PartySoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile
    var soundEnabled: Boolean = true

    fun playTone(freqHz: Double, durationMs: Int = 120, volume: Float = 0.28f) {
        if (!soundEnabled) return
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val numSamples = (sampleRate * durationMs / 1000).coerceAtLeast(64)
                val buffer = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * 8.0) * (1.0 - (i.toDouble() / numSamples) * 0.25)
                    val sample = sin(2.0 * PI * freqHz * t) * env * volume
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
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                kotlinx.coroutines.delay(durationMs.toLong() + 40L)
                track.stop()
                track.release()
            }
        }
    }

    fun playChimeSequence(notesHz: List<Double>, noteDurationMs: Int = 110) {
        if (!soundEnabled) return
        scope.launch {
            for (hz in notesHz) {
                playTone(hz, noteDurationMs, 0.25f)
                kotlinx.coroutines.delay((noteDurationMs * 0.78).toLong())
            }
        }
    }

    fun playGrabMic() = playChimeSequence(listOf(523.25, 659.25, 783.99), 90)
    fun playSuccess() = playChimeSequence(listOf(523.25, 659.25, 783.99, 1046.50), 100)
    fun playError() = playChimeSequence(listOf(240.0, 180.0), 130)
    fun playTap() = playTone(660.0, 55, 0.16f)
}

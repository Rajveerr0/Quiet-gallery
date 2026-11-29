package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure procedural ambient night sound generator (soft midnight breeze + distant harmonic chime drone).
 * Original synthesis requiring zero external audio files or storage permissions.
 * Strictly OFF by default and only active when explicitly enabled by the user.
 */
class AmbientSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var currentVolume: Float = 0.35f

    @Volatile
    private var shouldPlay: Boolean = false

    fun updateState(enabled: Boolean, volume: Float, isAppForeground: Boolean) {
        currentVolume = volume.coerceIn(0f, 1f)
        val targetPlay = enabled && isAppForeground && currentVolume > 0.01f
        if (targetPlay == shouldPlay) return
        shouldPlay = targetPlay
        if (shouldPlay) {
            startPlayback()
        } else {
            stopPlayback()
        }
    }

    private fun startPlayback() {
        if (playJob?.isActive == true) return
        playJob = scope.launch {
            val sampleRate = 22050
            val bufferSamples = 2048
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            audioTrack = track
            runCatching { track.play() }

            val pcm = ShortArray(bufferSamples)
            var sampleIndex = 0L
            // Gentle D-minor pentatonic drone frequencies (D3, A3, F4)
            val f1 = 146.83
            val f2 = 220.00
            val f3 = 349.23
            var noiseState = 0.0

            while (isActive && shouldPlay) {
                val vol = currentVolume * 0.22f
                for (i in 0 until bufferSamples) {
                    val t = sampleIndex.toDouble() / sampleRate
                    // Slow breathing envelope
                    val swell = 0.65 + 0.35 * sin(2.0 * PI * 0.08 * t)
                    val chimeSwell = (0.5 + 0.5 * sin(2.0 * PI * 0.14 * t)) *
                        (0.5 + 0.5 * sin(2.0 * PI * 0.03 * t))

                    val pad = 0.50 * sin(2.0 * PI * f1 * t) +
                        0.32 * sin(2.0 * PI * f2 * t) +
                        0.18 * chimeSwell * sin(2.0 * PI * f3 * t)

                    // Very soft low-pass filtered breeze whisper
                    val pseudoRand = ((sampleIndex * 1103515245L + 12345L) and 0x7FFFFFFFL).toDouble() / 0x7FFFFFFFL - 0.5
                    noiseState = noiseState * 0.985 + pseudoRand * 0.015
                    val breeze = noiseState * 1.8

                    val mixed = (pad * swell + breeze) * vol
                    val clamped = mixed.coerceIn(-0.95, 0.95)
                    pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                    sampleIndex++
                }
                val written = runCatching {
                    track.write(pcm, 0, bufferSamples)
                }.getOrDefault(-1)
                if (written < 0) break
            }

            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
            if (audioTrack === track) {
                audioTrack = null
            }
        }
    }

    private fun stopPlayback() {
        shouldPlay = false
        playJob?.cancel()
        playJob = null
    }

    fun release() {
        stopPlayback()
    }
}

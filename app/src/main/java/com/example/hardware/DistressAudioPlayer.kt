package com.example.hardware

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates a crisp high-visibility rescue whistle tone (2750 Hz sine wave)
 * synchronized with Morse and Strobe flashes using Android's AudioTrack.
 */
class DistressAudioPlayer {

    private val sampleRate = 44100
    private val frequencyHz = 2750.0
    private val lock = Any()
    private var audioTrack: AudioTrack? = null
    private var isPlaying = false

    private val pcmSamples: ShortArray by lazy {
        // Generate an exact integer number of cycles (~200ms seamless loop buffer)
        val cycles = 550
        val numSamples = ((cycles.toDouble() / frequencyHz) * sampleRate).toInt()
        ShortArray(numSamples) { i ->
            val angle = 2.0 * PI * i * frequencyHz / sampleRate
            (sin(angle) * Short.MAX_VALUE * 0.55).toInt().toShort()
        }
    }

    private fun ensureTrack(): AudioTrack? {
        audioTrack?.let { if (it.state == AudioTrack.STATE_INITIALIZED) return it }
        return try {
            val bufferSizeBytes = pcmSamples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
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
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state == AudioTrack.STATE_INITIALIZED) {
                track.write(pcmSamples, 0, pcmSamples.size)
                track.setLoopPoints(0, pcmSamples.size, -1)
                audioTrack = track
                track
            } else {
                track.release()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun setToneActive(active: Boolean) {
        synchronized(lock) {
            if (active == isPlaying) return
            val track = ensureTrack() ?: return
            try {
                if (active) {
                    track.setVolume(1.0f)
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }
                    isPlaying = true
                } else {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.pause()
                        track.setPlaybackHeadPosition(0)
                    }
                    isPlaying = false
                }
            } catch (_: Exception) {
                isPlaying = false
            }
        }
    }

    fun release() {
        synchronized(lock) {
            isPlaying = false
            try {
                audioTrack?.stop()
                audioTrack?.release()
            } catch (_: Exception) {
                // Safe ignore
            } finally {
                audioTrack = null
            }
        }
    }
}

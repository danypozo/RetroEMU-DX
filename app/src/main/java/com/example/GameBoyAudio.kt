package com.example

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log

class GameBoyAudio {
    private val audioLock = Any()
    private var audioTrack: AudioTrack? = null
    private var sampleRate = 44100
    private var isPlaying = false
    private var isMuted = false

    private var lastUnderrunCount = 0

    fun start(targetRate: Int = 44100) {
        synchronized(audioLock) {
            val rate = if (targetRate in 8000..96000) targetRate else 44100
            if (isPlaying && audioTrack != null) {
                if (sampleRate == rate) {
                    if (audioTrack?.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        try {
                            audioTrack?.play()
                        } catch (_: Throwable) {}
                    }
                    return
                }
                stop()
            }
            sampleRate = rate
            try {
                val minBufSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                // Generous buffer sizing to prevent crackling and audio stuttering in CD and 3D systems
                val bufferSize = (minBufSize * 6).coerceIn(24576, 65536)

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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                // Pre-fill ~45ms of stereo silence BEFORE play() so the hardware mixer has a cushion
                // and never underruns on the first frames or during minor CD sector reads
                val prefillShorts = ((sampleRate / 22) * 2).coerceIn(2048, 8192)
                val silence = ShortArray(prefillShorts)
                track.write(silence, 0, prefillShorts, AudioTrack.WRITE_NON_BLOCKING)

                track.play()
                lastUnderrunCount = try { track.underrunCount } catch (_: Throwable) { 0 }
                audioTrack = track
                isPlaying = true
            } catch (e: Throwable) {
                Log.e("GameBoyAudio", "Failed to start AudioTrack", e)
            }
        }
    }

    fun write(samples: ShortArray, count: Int) {
        if (isMuted || count <= 0) return
        synchronized(audioLock) {
            if (isMuted || count <= 0) return
            if (audioTrack == null || !isPlaying) {
                start(sampleRate)
            }
            try {
                val track = audioTrack ?: return
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play()
                }
                // If an audio buffer underrun occurred, inject a small ~20ms silent cushion to stop continuous crackling
                try {
                    val curUnderruns = track.underrunCount
                    if (curUnderruns > lastUnderrunCount) {
                        lastUnderrunCount = curUnderruns
                        val cushionShorts = ((sampleRate / 50) * 2).coerceIn(1024, 4096)
                        track.write(ShortArray(cushionShorts), 0, cushionShorts, AudioTrack.WRITE_NON_BLOCKING)
                    }
                } catch (_: Throwable) {}
                track.write(samples, 0, count, AudioTrack.WRITE_NON_BLOCKING)
            } catch (e: Exception) {
                Log.e("GameBoyAudio", "Audio write error", e)
                try {
                    start(sampleRate)
                } catch (_: Throwable) {}
            } catch (t: Throwable) {
                Log.e("GameBoyAudio", "Critical audio write error", t)
            }
        }
    }

    fun flush() {
        synchronized(audioLock) {
            try {
                audioTrack?.flush()
                audioTrack?.let { track ->
                    val cushionShorts = ((sampleRate / 30) * 2).coerceIn(1536, 4096)
                    track.write(ShortArray(cushionShorts), 0, cushionShorts, AudioTrack.WRITE_NON_BLOCKING)
                }
            } catch (e: Throwable) {
                Log.e("GameBoyAudio", "Audio flush error", e)
            }
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
    }

    fun isMuted(): Boolean = isMuted

    fun stop() {
        synchronized(audioLock) {
            isPlaying = false
            try {
                audioTrack?.pause()
                audioTrack?.flush()
                audioTrack?.release()
            } catch (e: Throwable) {
                Log.e("GameBoyAudio", "Error stopping audio", e)
            } finally {
                audioTrack = null
            }
        }
    }
}

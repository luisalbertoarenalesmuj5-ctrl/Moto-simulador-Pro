package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight real-time procedural motorcycle exhaust synthesizer.
 * Avoids bundled audio bloat and responds smoothly to RPM, throttle, and cylinder count.
 */
class EngineAudioSynth {
    private var track: AudioTrack? = null
    @Volatile private var running = false
    @Volatile private var muted = false
    @Volatile private var targetFreqHz = 55f
    @Volatile private var targetVolume = 0.0f
    @Volatile private var cylinderFactor = 2

    private var worker: Thread? = null

    fun start() {
        if (running) return
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

        try {
            val audioTrack = AudioTrack.Builder()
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

            track = audioTrack
            audioTrack.play()
            running = true

            worker = Thread {
                val buf = ShortArray(512)
                var phase = 0.0
                var currentFreq = 55.0
                var currentVol = 0.0
                while (running) {
                    val tf = targetFreqHz.toDouble()
                    val tv = if (muted) 0.0 else targetVolume.toDouble()
                    val cyl = cylinderFactor
                    for (i in buf.indices) {
                        currentFreq += (tf - currentFreq) * 0.015
                        currentVol += (tv - currentVol) * 0.02
                        phase += (2.0 * PI * currentFreq) / sampleRate
                        if (phase > 2.0 * PI * 100.0) phase -= 2.0 * PI * 100.0

                        // Sculpt distinct exhaust character per engine layout
                        val fundamental = sin(phase)
                        val harmonic2 = sin(phase * 2.0) * 0.42
                        val harmonic3 = sin(phase * if (cyl == 4) 4.0 else 3.0) * 0.24
                        val pulse = if (cyl == 1) {
                            (sin(phase * 0.5) * 0.35 + 0.65)
                        } else {
                            1.0
                        }
                        val sample = (fundamental + harmonic2 + harmonic3) * pulse * currentVol
                        buf[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                    }
                    try {
                        audioTrack.write(buf, 0, buf.size)
                    } catch (_: Throwable) {
                        break
                    }
                }
            }.apply {
                isDaemon = true
                name = "MotoAudioSynth"
                start()
            }
        } catch (_: Throwable) {
            running = false
        }
    }

    fun updateTelemetry(
        basePitchHz: Float,
        cylinders: Int,
        rpmRatio: Float,
        throttleActive: Boolean,
        mounted: Boolean
    ) {
        cylinderFactor = cylinders
        if (!mounted) {
            targetVolume = 0.02f
            targetFreqHz = basePitchHz * 0.55f
            return
        }
        val clamped = rpmRatio.coerceIn(0.08f, 1.05f)
        targetFreqHz = basePitchHz * (0.48f + clamped * 2.35f)
        targetVolume = if (throttleActive) 0.22f + clamped * 0.14f else 0.08f + clamped * 0.06f
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    fun isMuted(): Boolean = muted

    fun stop() {
        running = false
        try {
            worker?.join(250)
        } catch (_: Throwable) {
        }
        worker = null
        try {
            track?.pause()
            track?.flush()
            track?.release()
        } catch (_: Throwable) {
        }
        track = null
    }
}

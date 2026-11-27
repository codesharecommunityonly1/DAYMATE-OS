package com.daymate.voice.audio

import kotlin.math.sqrt

/** A bounded PCM frame. Audio capture itself is supplied by a platform adapter. */
data class AudioFrame(
    val sequence: Long,
    val sampleRateHz: Int,
    val channels: Int,
    val samples: List<Short>,
) {
    init {
        require(sequence >= 0L) { "frame sequence must not be negative" }
        require(sampleRateHz in SUPPORTED_SAMPLE_RATES) { "sample rate is not supported" }
        require(channels in 1..2) { "channel count must be 1 or 2" }
        require(samples.isNotEmpty()) { "frame must contain samples" }
        require(samples.size % channels == 0) { "sample count must be divisible by channels" }
    }

    companion object {
        val SUPPORTED_SAMPLE_RATES = setOf(16_000, 48_000)
    }
}

/** Boundary for a real microphone source. No hardware is accessed here. */
interface AudioCaptureAdapter {
    val id: String
    fun isAvailable(): Boolean
    fun start(): Boolean
    fun stop()
    fun nextFrame(): AudioFrame?
}

/** Boundary for a real audio output device used by spoken feedback. */
interface AudioRenderAdapter {
    val id: String
    fun isAvailable(): Boolean
    fun render(frame: AudioFrame): Boolean
}

object AudioFrameMetrics {
    /** Root-mean-square amplitude normalised to 0.0..1.0. */
    fun normalisedRms(frame: AudioFrame): Double {
        var sum = 0.0
        frame.samples.forEach { sample ->
            val value = sample.toDouble() / Short.MAX_VALUE
            sum += value * value
        }
        return sqrt(sum / frame.samples.size).coerceIn(0.0, 1.0)
    }
}

package com.daymate.voice.wakeword

import com.daymate.voice.audio.AudioFrame
import com.daymate.voice.audio.AudioFrameMetrics

/**
 * Model-independent wake word contract.
 *
 * A real detector requires an approved local model and a native/engine adapter.
 * No model, weights or audio inference is present in this repository.
 */
interface WakeWordDetector {
    val config: WakeWordConfig
    fun detect(frame: AudioFrame): WakeWordResult
}

data class WakeWordConfig(
    val phraseId: String,
    val sampleRateHz: Int,
    val threshold: Double,
) {
    init {
        require(phraseId.matches(PHRASE_PATTERN)) { "wake word phrase id is malformed" }
        require(sampleRateHz == 16_000) { "wake word reference rate is 16000 Hz" }
        require(threshold in 0.0..1.0) { "wake word threshold must be between 0 and 1" }
    }

    companion object {
        private val PHRASE_PATTERN = Regex("^[a-z][a-z0-9_]{2,31}$")
    }
}

data class WakeWordResult(
    val detected: Boolean,
    val score: Double,
)

/**
 * Deterministic amplitude gate for tests and API wiring only.
 *
 * This is not speech recognition and must not be represented as a trained
 * wake word engine.
 */
class ThresholdWakeWordGate(override val config: WakeWordConfig) : WakeWordDetector {
    override fun detect(frame: AudioFrame): WakeWordResult {
        require(frame.sampleRateHz == config.sampleRateHz) { "frame rate does not match configuration" }
        val score = AudioFrameMetrics.normalisedRms(frame)
        return WakeWordResult(score >= config.threshold, score)
    }
}

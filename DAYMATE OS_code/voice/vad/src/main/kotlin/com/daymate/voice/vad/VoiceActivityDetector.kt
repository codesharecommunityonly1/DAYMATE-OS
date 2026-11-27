package com.daymate.voice.vad

import com.daymate.voice.audio.AudioFrame
import com.daymate.voice.audio.AudioFrameMetrics

enum class VadDecision {
    SILENCE,
    SPEECH,
}

/** Platform-neutral voice activity detection boundary. */
interface VoiceActivityDetector {
    val threshold: Double
    fun detect(frame: AudioFrame): VadDecision
}

/** Simple energy detector suitable for deterministic offline tests. */
class EnergyVoiceActivityDetector(
    override val threshold: Double = DEFAULT_THRESHOLD,
) : VoiceActivityDetector {
    init {
        require(threshold in 0.0..1.0) { "VAD threshold must be between 0 and 1" }
    }

    override fun detect(frame: AudioFrame): VadDecision =
        if (AudioFrameMetrics.normalisedRms(frame) >= threshold) VadDecision.SPEECH else VadDecision.SILENCE

    companion object {
        const val DEFAULT_THRESHOLD = 0.08
    }
}

package com.daymate.voice.tts

/** Bounded spoken response. Text is never retained by this model. */
data class Utterance(
    val text: String,
    val languageTag: String,
) {
    init {
        require(text.isNotBlank()) { "utterance text must not be blank" }
        require(text.length <= MAX_LENGTH) { "utterance text is too long" }
        require(languageTag.isNotBlank()) { "language tag must not be blank" }
    }

    companion object {
        const val MAX_LENGTH = 500
    }
}

sealed class SynthesisResult {
    data class Scheduled(val utteranceId: String) : SynthesisResult()
    data class Unavailable(val reason: String) : SynthesisResult()
}

/** Boundary for an approved local text-to-speech engine. */
interface SpeechSynthesisAdapter {
    val id: String
    fun supports(languageTag: String): Boolean
    fun synthesize(utterance: Utterance): SynthesisResult
}

/** Explicit unavailable adapter; no voice data or engine is bundled. */
class UnavailableSpeechSynthesisAdapter : SpeechSynthesisAdapter {
    override val id: String = "unavailable-tts"

    override fun supports(languageTag: String): Boolean = true

    override fun synthesize(utterance: Utterance): SynthesisResult =
        SynthesisResult.Unavailable("no local text-to-speech engine is installed")
}

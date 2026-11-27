package com.daymate.voice.asr

import com.daymate.voice.audio.AudioFrame

enum class SpeechEngineKind {
    LOCAL_MODEL,
    TEST_ONLY,
    UNAVAILABLE,
}

/** Engine result is explicit: an unavailable engine never silently invents text. */
sealed class SpeechRecognitionResult {
    data class Transcript(val text: String, val languageTag: String) : SpeechRecognitionResult()
    data class Unavailable(val reason: String) : SpeechRecognitionResult()
}

/** Boundary for an approved offline speech recognition engine. */
interface SpeechRecognitionAdapter {
    val id: String
    val kind: SpeechEngineKind
    fun supports(languageTag: String): Boolean
    fun transcribe(frame: AudioFrame): SpeechRecognitionResult
}

/** Registers adapters by language. No engine is bundled or downloaded. */
class OfflineSpeechEngineRegistry {
    private val adapters = LinkedHashMap<String, SpeechRecognitionAdapter>()

    fun register(adapter: SpeechRecognitionAdapter): Boolean {
        if (adapters.containsKey(adapter.id)) return false
        adapters[adapter.id] = adapter
        return true
    }

    fun select(languageTag: String): SpeechRecognitionAdapter? =
        adapters.values.firstOrNull { it.supports(languageTag) }

    fun all(): List<SpeechRecognitionAdapter> = adapters.values.toList()
}

/** Explicit unavailable adapter used to keep the pipeline testable without a model. */
class UnavailableSpeechRecognitionAdapter : SpeechRecognitionAdapter {
    override val id: String = "unavailable-asr"
    override val kind: SpeechEngineKind = SpeechEngineKind.UNAVAILABLE

    override fun supports(languageTag: String): Boolean = true

    override fun transcribe(frame: AudioFrame): SpeechRecognitionResult =
        SpeechRecognitionResult.Unavailable("no local speech recognition engine is installed")
}

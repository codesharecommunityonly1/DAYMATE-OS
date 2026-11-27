package com.daymate.voice.language

data class LanguageDetection(
    val languageTag: String,
    val confidence: Double,
    val method: String,
)

/**
 * Deterministic language detection architecture.
 *
 * This is a script/token heuristic, not a trained language identifier. It
 * recognises Devanagari Hindi, English command tokens and romanised Hinglish
 * command tokens. A real identifier can be added later behind the same result
 * model without changing callers.
 */
object LanguageDetector {
    private val DEVANAGARI = Regex("[\\u0900-\\u097F]")
    private val ENGLISH_TOKENS = Regex(
        "(?i)\\b(note|remind|reminder|open|play|pause|next|previous|say|settings|yes|no|cancel)\\b",
    )
    private val HINGLISH_TOKENS = Regex(
        "(?i)\\b(nota|banao|banayo|likho|yaad|dilao|khol|kholo|chalao|rok|suno|badlo)\\b",
    )

    fun detect(
        text: String,
        supported: Set<String> = DEFAULT_SUPPORTED_LANGUAGES,
    ): LanguageDetection? {
        if (text.isBlank()) return null
        val candidate = when {
            DEVANAGARI.containsMatchIn(text) -> "hi"
            HINGLISH_TOKENS.containsMatchIn(text) -> "hinglish"
            ENGLISH_TOKENS.containsMatchIn(text) -> "en"
            else -> return null
        }
        val resolved = when (candidate) {
            "hi" -> listOf("hi-IN", "hi").firstOrNull { it in supported }
            "hinglish" -> listOf("en-IN", "en").firstOrNull { it in supported }
            else -> listOf("en-IN", "en").firstOrNull { it in supported }
        } ?: return null
        val (method, confidence) = when (candidate) {
            "hi" -> "devanagari_script" to 0.95
            "hinglish" -> "hinglish_romanized" to 0.75
            else -> "english_token" to 0.70
        }
        return LanguageDetection(resolved, confidence, method)
    }

    val DEFAULT_SUPPORTED_LANGUAGES: Set<String> = setOf("en", "en-IN", "hi", "hi-IN")
}

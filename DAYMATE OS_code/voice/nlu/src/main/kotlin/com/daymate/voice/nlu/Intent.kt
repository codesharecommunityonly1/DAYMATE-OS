package com.daymate.voice.nlu

/**
 * Deterministic intent parsing for the typed action allow-list.
 *
 * This is not a trained NLU engine. It recognises a small set of English,
 * Hindi and romanised Hinglish phrases and returns explicit unsupported
 * results otherwise. A future engine must produce the same [Intent] values or
 * an explicit unsupported result; it must never emit raw executable commands.
 */
enum class IntentKind {
    CREATE_NOTE,
    CREATE_REMINDER,
    OPEN_APPLICATION,
    OPEN_SETTINGS,
    MEDIA_CONTROL,
    SETTINGS_CONTROL,
    UNSUPPORTED,
}

data class Intent(
    val kind: IntentKind,
    val languageTag: String,
    val slots: Map<String, String>,
    val confidence: Double,
)

object RuleBasedIntentParser {
    private val NOTE = Regex("(?i)\\b(note|notes|nota|likho|banao|banayo)\\b")
    private val REMINDER = Regex("(?i)\\b(remind|reminder|yaad|dilao)\\b")
    private val OPEN = Regex("(?i)\\b(open|launch|khol|kholo)\\b")
    private val SETTINGS = Regex("(?i)\\b(settings|setting|configure|badlo)\\b")
    private val CONTROL_SETTING = Regex("(?i)\\b(configure|change|set|badlo)\\b")
    private val MEDIA = Regex("(?i)\\b(play|pause|next|previous|stop|chalao|rok)\\b")
    private val APP_ALIAS = Regex("(?i)\\b(notes?|tasks?|files?)\\b")
    private val COMMAND = Regex("(?i)\\b(play|pause|next|previous|stop|chalao|rok)\\b")

    fun parse(text: String, languageTag: String): Intent {
        if (text.isBlank()) return Intent(IntentKind.UNSUPPORTED, languageTag, emptyMap(), 0.0)
        val freeText = text.trim().take(240)
        val hasSettings = SETTINGS.containsMatchIn(text)
        val hasControl = CONTROL_SETTING.containsMatchIn(text)

        val kind = when {
            hasSettings && hasControl && !OPEN.containsMatchIn(text) -> IntentKind.SETTINGS_CONTROL
            hasSettings && OPEN.containsMatchIn(text) -> IntentKind.OPEN_SETTINGS
            OPEN.containsMatchIn(text) && APP_ALIAS.containsMatchIn(text) -> IntentKind.OPEN_APPLICATION
            REMINDER.containsMatchIn(text) -> IntentKind.CREATE_REMINDER
            NOTE.containsMatchIn(text) -> IntentKind.CREATE_NOTE
            OPEN.containsMatchIn(text) -> IntentKind.OPEN_APPLICATION
            MEDIA.containsMatchIn(text) -> IntentKind.MEDIA_CONTROL
            hasSettings -> IntentKind.OPEN_SETTINGS
            else -> IntentKind.UNSUPPORTED
        }

        val slots = when (kind) {
            IntentKind.CREATE_NOTE, IntentKind.CREATE_REMINDER -> mapOf("text" to freeText)
            IntentKind.OPEN_APPLICATION -> {
                val alias = APP_ALIAS.find(text)?.value?.lowercase()
                if (alias.isNullOrBlank()) emptyMap() else mapOf("app" to alias)
            }

            IntentKind.MEDIA_CONTROL -> {
                val command = COMMAND.find(text)?.value?.lowercase()
                if (command.isNullOrBlank()) emptyMap() else mapOf("command" to command)
            }

            IntentKind.OPEN_SETTINGS ->
                if (freeText.contains("voice", ignoreCase = true)) {
                    mapOf("destination" to "voice_assistant")
                } else {
                    mapOf("destination" to "about")
                }

            IntentKind.SETTINGS_CONTROL, IntentKind.UNSUPPORTED -> emptyMap()
        }
        val confidence = when (kind) {
            IntentKind.UNSUPPORTED -> 0.0
            IntentKind.SETTINGS_CONTROL -> 0.75
            else -> 0.75
        }
        return Intent(kind, languageTag, slots, confidence)
    }
}

package com.daymate.voice.safety

import com.daymate.voice.nlu.Intent
import com.daymate.voice.nlu.IntentKind

/** Safety decision for a planned voice action. No user identity is stored. */
sealed class VoiceSafetyDecision {
    data class Allow(val reason: String) : VoiceSafetyDecision()
    data class RequireConfirmation(val prompt: String) : VoiceSafetyDecision()
    data class Reject(val reason: String) : VoiceSafetyDecision()
}

/**
 * Fail-closed voice policy. Any unsupported language, unsafe slot or settings
 * mutation is rejected before a plan is allowed to reach the canonical core.
 */
object VoiceSafetyGate {
    const val MIN_CONFIDENCE = 0.60
    private val SUPPORTED_LANGUAGE_TAGS = setOf("en", "en-IN", "hi", "hi-IN")
    private val FORBIDDEN_SLOT_TOKENS = Regex("(?i)(shell|exec|sudo|rm\\s+-rf|/bin/|;|\\||`|\\$\\()")
    private val ALLOWED_SLOT_KEYS = setOf("text", "app", "command", "destination")

    fun evaluate(intent: Intent): VoiceSafetyDecision {
        if (intent.languageTag !in SUPPORTED_LANGUAGE_TAGS) {
            return VoiceSafetyDecision.Reject("unsupported language tag")
        }
        if (intent.confidence < MIN_CONFIDENCE) {
            return VoiceSafetyDecision.Reject("low confidence; ask the user to repeat")
        }
        if (intent.slots.keys.any { it !in ALLOWED_SLOT_KEYS }) {
            return VoiceSafetyDecision.Reject("unsupported slot")
        }
        if (intent.slots.values.any { FORBIDDEN_SLOT_TOKENS.containsMatchIn(it) }) {
            return VoiceSafetyDecision.Reject("unsafe slot content")
        }
        return when (intent.kind) {
            IntentKind.CREATE_NOTE,
            IntentKind.OPEN_APPLICATION,
            IntentKind.OPEN_SETTINGS,
            IntentKind.MEDIA_CONTROL,
            -> VoiceSafetyDecision.Allow("low-risk typed action")

            IntentKind.CREATE_REMINDER ->
                VoiceSafetyDecision.RequireConfirmation("Create this reminder?")

            IntentKind.SETTINGS_CONTROL ->
                VoiceSafetyDecision.Reject("settings control is not supported by the typed core")

            IntentKind.UNSUPPORTED ->
                VoiceSafetyDecision.Reject("unsupported intent")
        }
    }
}

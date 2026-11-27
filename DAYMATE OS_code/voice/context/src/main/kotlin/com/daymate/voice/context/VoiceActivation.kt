package com.daymate.voice.context

/** Activation paths. Push-to-talk is the only enabled path by default. */
enum class VoiceActivation {
    PUSH_TO_TALK,
    WAKE_WORD,
}

/**
 * Deterministic activation policy. A local wake word remains disabled unless a
 * platform layer explicitly supplies a model and enables it; no model is part
 * of this repository.
 */
data class VoiceActivationPolicy(
    val pushToTalkOnly: Boolean = true,
    val wakeWordEnabled: Boolean = false,
) {
    fun allows(activation: VoiceActivation): Boolean = when (activation) {
        VoiceActivation.PUSH_TO_TALK -> true
        VoiceActivation.WAKE_WORD -> !pushToTalkOnly && wakeWordEnabled
    }

    companion object {
        val DEFAULT = VoiceActivationPolicy()
    }
}

/** Privacy invariants for a platform-neutral voice turn. */
data class VoicePrivacyPolicy(
    val localOnly: Boolean = true,
    val retainAudio: Boolean = false,
    val retainTranscript: Boolean = false,
) {
    companion object {
        val DEFAULT = VoicePrivacyPolicy()
    }
}

object VoicePrivacyGuard {
    fun accepts(policy: VoicePrivacyPolicy): Boolean =
        policy.localOnly && !policy.retainAudio && !policy.retainTranscript
}

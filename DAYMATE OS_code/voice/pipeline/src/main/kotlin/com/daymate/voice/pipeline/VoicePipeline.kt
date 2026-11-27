package com.daymate.voice.pipeline

import com.daymate.voice.asr.SpeechRecognitionAdapter
import com.daymate.voice.asr.SpeechRecognitionResult
import com.daymate.voice.audio.AudioFrame
import com.daymate.voice.context.VoiceActivation
import com.daymate.voice.context.VoiceActivationPolicy
import com.daymate.voice.context.VoicePrivacyGuard
import com.daymate.voice.context.VoicePrivacyPolicy
import com.daymate.voice.language.LanguageDetection
import com.daymate.voice.language.LanguageDetector
import com.daymate.voice.nlu.Intent
import com.daymate.voice.nlu.RuleBasedIntentParser
import com.daymate.voice.planner.ActionPlanner
import com.daymate.voice.planner.PlannedAction
import com.daymate.voice.safety.VoiceSafetyDecision
import com.daymate.voice.safety.VoiceSafetyGate
import com.daymate.voice.session.VoiceSessionController

/** One deterministic turn. No audio hardware, engine model or action executor is used. */
data class VoicePipelineResult(
    val detection: LanguageDetection?,
    val transcript: String?,
    val intent: Intent?,
    val plannedAction: PlannedAction?,
    val reason: String,
    val safetyDecision: VoiceSafetyDecision? = null,
)

/**
 * Wires the local voice architecture together through explicit privacy,
 * activation, safety and planning boundaries.
 *
 * The ASR adapter is injected; this class cannot transcribe audio by itself.
 * An unavailable adapter yields an explicit result instead of fabricating text.
 */
class VoicePipeline(
    private val asr: SpeechRecognitionAdapter,
    private val session: VoiceSessionController = VoiceSessionController(),
    private val activationPolicy: VoiceActivationPolicy = VoiceActivationPolicy.DEFAULT,
    private val privacyPolicy: VoicePrivacyPolicy = VoicePrivacyPolicy.DEFAULT,
) {
    fun process(
        frame: AudioFrame,
        activation: VoiceActivation = VoiceActivation.PUSH_TO_TALK,
    ): VoicePipelineResult {
        if (!VoicePrivacyGuard.accepts(privacyPolicy)) {
            return VoicePipelineResult(null, null, null, null, "privacy policy is not local-only")
        }
        if (!activationPolicy.allows(activation)) {
            return VoicePipelineResult(null, null, null, null, "activation path is disabled")
        }
        if (!session.startListening()) {
            return VoicePipelineResult(null, null, null, null, "session is not idle")
        }

        val recognition = asr.transcribe(frame)
        val transcript = when (recognition) {
            is SpeechRecognitionResult.Unavailable ->
                return VoicePipelineResult(null, null, null, null, recognition.reason).also { session.fail() }
            is SpeechRecognitionResult.Transcript -> recognition.text
        }
        session.transcriptReceived()

        val detection = LanguageDetector.detect(transcript)
            ?: return VoicePipelineResult(null, transcript, null, null, "language not supported").also { session.fail() }
        session.planningStarted()

        val intent = RuleBasedIntentParser.parse(transcript, detection.languageTag)
        val decision = VoiceSafetyGate.evaluate(intent)
        if (decision is VoiceSafetyDecision.Reject) {
            session.fail()
            return VoicePipelineResult(detection, transcript, intent, null, decision.reason, decision)
        }
        val plan = ActionPlanner.plan(intent)
        if (plan == null) {
            session.fail()
            return VoicePipelineResult(detection, transcript, intent, null, "no typed action planned", decision)
        }

        if (decision is VoiceSafetyDecision.RequireConfirmation) {
            session.confirmationRequested()
            return VoicePipelineResult(detection, transcript, intent, plan, "confirmation_required", decision)
        }
        session.responseStarted()
        return VoicePipelineResult(detection, transcript, intent, plan, "planned", decision)
    }

    fun sessionState() = session.state()
}

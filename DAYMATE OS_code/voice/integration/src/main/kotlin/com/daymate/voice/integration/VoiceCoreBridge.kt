package com.daymate.voice.integration

import com.daymate.core.ActionCategory
import com.daymate.core.ActionError
import com.daymate.core.ActionErrorCode
import com.daymate.core.ActionParameters
import com.daymate.core.CoreOutcome
import com.daymate.core.CreateNoteParameters
import com.daymate.core.DaymateAction
import com.daymate.core.DaymateActionTypes
import com.daymate.core.DaymateCore
import com.daymate.core.MediaCommand
import com.daymate.core.MediaControlParameters
import com.daymate.core.OpenAppParameters
import com.daymate.core.Requester
import com.daymate.core.RequesterType
import com.daymate.core.SetReminderParameters
import com.daymate.core.SettingsDestination
import com.daymate.core.SettingsNavigationParameters
import com.daymate.voice.pipeline.VoicePipelineResult
import com.daymate.voice.planner.PlannedAction
import com.daymate.voice.safety.VoiceSafetyDecision
import com.daymate.voice.safety.VoiceSafetyGate

/** Status of one deterministic hand-off from voice planning to the canonical core. */
enum class VoiceBridgeStatus {
    SUBMITTED,
    AWAITING_CONFIRMATION,
    CANCELLED,
    REJECTED,
    UNAVAILABLE,
}

data class VoiceBridgeResult(
    val status: VoiceBridgeStatus,
    val requestId: String,
    val reason: String,
    val receiptId: String? = null,
    val confirmationToken: String? = null,
    val error: ActionError? = null,
)

private data class PendingVoiceSubmission(
    val action: com.daymate.core.DaymateAction,
    val reason: String,
)

/**
 * Explicit bridge from a deterministic voice turn to the canonical typed core.
 *
 * It does not execute audio, query a model or write a command string. Every
 * planned field is mapped to a closed parameter type before submission.
 */
class VoiceCoreBridge(
    private val core: DaymateCore,
    private val requester: Requester = Requester("voice-input", RequesterType.VOICE),
    private val languageTag: String = "en-IN",
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private var pendingSequence = 0L
    private val pending = LinkedHashMap<String, PendingVoiceSubmission>()

    fun submit(turn: VoicePipelineResult, requestId: String): VoiceBridgeResult {
        if (!REQUEST_ID.matches(requestId)) {
            return rejected(requestId, "request id must be a short identifier")
        }
        val intent = turn.intent
            ?: return rejected(requestId, turn.reason.ifBlank { "voice intent is unavailable" })
        val plan = turn.plannedAction
            ?: return rejected(requestId, turn.reason.ifBlank { "typed plan is unavailable" })

        val safety = VoiceSafetyGate.evaluate(intent)
        if (safety is VoiceSafetyDecision.Reject) {
            return rejected(requestId, safety.reason)
        }

        val action = mapAction(plan, requestId)
            ?: return VoiceBridgeResult(
                VoiceBridgeStatus.UNAVAILABLE,
                requestId,
                "planned action has no typed core mapping",
            )

        if (safety is VoiceSafetyDecision.RequireConfirmation) {
            pendingSequence++
            val token = "voice-confirm-$pendingSequence"
            pending[token] = PendingVoiceSubmission(action, safety.prompt)
            return VoiceBridgeResult(
                status = VoiceBridgeStatus.AWAITING_CONFIRMATION,
                requestId = requestId,
                reason = safety.prompt,
                confirmationToken = token,
            )
        }
        return dispatch(action, "dispatched through canonical core")
    }

    /**
     * Resolves one pending voice confirmation. Only touch or system requesters
     * may approve; the token is consumed exactly once.
     */
    fun confirm(token: String, approved: Boolean, requester: Requester): VoiceBridgeResult {
        val submission = pending.remove(token)
            ?: return VoiceBridgeResult(
                VoiceBridgeStatus.REJECTED,
                token,
                "confirmation token is not pending",
            )
        if (requester.type !in setOf(RequesterType.TOUCH, RequesterType.SYSTEM)) {
            pending[token] = submission
            return VoiceBridgeResult(
                VoiceBridgeStatus.REJECTED,
                submission.action.requestId,
                "requester cannot confirm a voice action",
            )
        }
        if (!approved) {
            return VoiceBridgeResult(
                VoiceBridgeStatus.CANCELLED,
                submission.action.requestId,
                "voice action was cancelled by the user",
            )
        }
        return dispatch(submission.action, submission.reason, requester)
    }

    private fun dispatch(
        action: DaymateAction,
        reason: String,
        approver: Requester? = null,
    ): VoiceBridgeResult {
        val outcome = core.submit(action)
        if (outcome is CoreOutcome.AwaitingConfirmation &&
            approver != null &&
            approver.type in setOf(RequesterType.TOUCH, RequesterType.SYSTEM)
        ) {
            return when (val confirmed = core.confirm(outcome.confirmation.token, true, approver)) {
                is CoreOutcome.Dispatched -> VoiceBridgeResult(
                    status = VoiceBridgeStatus.SUBMITTED,
                    requestId = action.requestId,
                    reason = reason,
                    receiptId = confirmed.result.receipt?.receiptId,
                )

                is CoreOutcome.AwaitingConfirmation -> VoiceBridgeResult(
                    status = VoiceBridgeStatus.AWAITING_CONFIRMATION,
                    requestId = action.requestId,
                    reason = confirmed.confirmation.prompt,
                    confirmationToken = confirmed.confirmation.token,
                )

                is CoreOutcome.Rejected -> VoiceBridgeResult(
                    status = VoiceBridgeStatus.REJECTED,
                    requestId = action.requestId,
                    reason = confirmed.error.safeMessage,
                    error = confirmed.error,
                )

                is CoreOutcome.Cancelled -> VoiceBridgeResult(
                    status = VoiceBridgeStatus.CANCELLED,
                    requestId = action.requestId,
                    reason = "action was cancelled before dispatch",
                )
            }
        }
        return when (outcome) {
            is CoreOutcome.Dispatched -> VoiceBridgeResult(
                status = VoiceBridgeStatus.SUBMITTED,
                requestId = action.requestId,
                reason = reason,
                receiptId = outcome.result.receipt?.receiptId,
            )

            is CoreOutcome.AwaitingConfirmation -> VoiceBridgeResult(
                status = VoiceBridgeStatus.AWAITING_CONFIRMATION,
                requestId = action.requestId,
                reason = outcome.confirmation.prompt,
                confirmationToken = outcome.confirmation.token,
            )

            is CoreOutcome.Rejected -> VoiceBridgeResult(
                status = VoiceBridgeStatus.REJECTED,
                requestId = action.requestId,
                reason = outcome.error.safeMessage,
                error = outcome.error,
            )

            is CoreOutcome.Cancelled -> VoiceBridgeResult(
                status = VoiceBridgeStatus.CANCELLED,
                requestId = action.requestId,
                reason = "action was cancelled before dispatch",
            )
        }
    }

    private fun mapAction(plan: PlannedAction, requestId: String): DaymateAction? {
        val (category, parameters) = when (plan.actionTypeId) {
            DaymateActionTypes.CREATE_NOTE -> {
                val text = plan.parameters["text"]?.takeIf { it.isNotBlank() } ?: return null
                ActionCategory.NOTES to CreateNoteParameters(text.take(MAX_TITLE_LENGTH), text)
            }

            DaymateActionTypes.SET_REMINDER -> {
                val text = plan.parameters["text"]?.takeIf { it.isNotBlank() } ?: return null
                ActionCategory.TASKS to SetReminderParameters(text, DEFAULT_REMINDER_DELAY_MINUTES)
            }

            DaymateActionTypes.OPEN_APP -> {
                val packageName = plan.parameters["packageName"] ?: return null
                if (packageName !in core.policy.allowedPackages) return null
                ActionCategory.NAVIGATION to OpenAppParameters(packageName)
            }

            DaymateActionTypes.MEDIA_CONTROL -> {
                val command = when (plan.parameters["command"]?.lowercase()) {
                    "play" -> MediaCommand.PLAY
                    "pause" -> MediaCommand.PAUSE
                    "next" -> MediaCommand.NEXT
                    "previous" -> MediaCommand.PREVIOUS
                    "stop" -> MediaCommand.PAUSE
                    else -> return null
                }
                ActionCategory.MEDIA to MediaControlParameters(command)
            }

            DaymateActionTypes.NAVIGATE_SETTINGS -> {
                val destination = when (plan.parameters["destination"]?.lowercase()) {
                    "about" -> SettingsDestination.ABOUT
                    "voice_assistant" -> SettingsDestination.VOICE_ASSISTANT
                    "network" -> SettingsDestination.NETWORK
                    "display" -> SettingsDestination.DISPLAY
                    "accessibility" -> SettingsDestination.ACCESSIBILITY
                    else -> return null
                }
                ActionCategory.NAVIGATION to SettingsNavigationParameters(destination)
            }

            else -> return null
        }
        return DaymateAction(
            requestId = requestId,
            typeId = plan.actionTypeId,
            category = category,
            parameters = parameters,
            requester = requester,
            languageTag = languageTag,
            createdAtMillis = clock(),
        )
    }

    private fun rejected(requestId: String, reason: String) = VoiceBridgeResult(
        status = VoiceBridgeStatus.REJECTED,
        requestId = requestId,
        reason = reason,
    )

    private fun VoiceSafetyDecision.safeReason(): String = when (this) {
        is VoiceSafetyDecision.Allow -> reason
        is VoiceSafetyDecision.RequireConfirmation -> prompt
        is VoiceSafetyDecision.Reject -> reason
    }

    companion object {
        private val REQUEST_ID = Regex("^[A-Za-z0-9_-]{4,64}$")
        private const val MAX_TITLE_LENGTH = 120
        const val DEFAULT_REMINDER_DELAY_MINUTES: Int = 15
    }
}

/**
 * Adapter from the canonical receipt authority to the voice execution boundary.
 * The default voice authority denies everything; this wiring must be supplied
 * explicitly by a platform integration that owns the canonical core.
 */
class CoreBackedValidationReceiptAuthority(
    private val authority: com.daymate.core.ValidationReceiptAuthority,
) : com.daymate.voice.actionengine.ValidationReceiptAuthority {
    override fun consume(
        receipt: com.daymate.voice.actionengine.ValidatedActionReceipt,
        requestId: String,
        actionTypeId: String,
        nowMillis: Long,
    ): Boolean = authority.consume(receipt, requestId, actionTypeId, nowMillis)
}

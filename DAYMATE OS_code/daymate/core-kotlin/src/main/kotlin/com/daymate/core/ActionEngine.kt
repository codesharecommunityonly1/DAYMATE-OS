package com.daymate.reference.core

enum class EngineRejection {
    INVALID_REQUEST,
    DUPLICATE_REQUEST,
    MISSING_CAPABILITY,
    DUPLICATE_TOKEN,
    INVALID_CONFIRMATION,
    EXPIRED_CONFIRMATION,
    INVALID_CONFIRMER,
}

sealed class EngineOutcome {
    data class Dispatched(val actionType: String, val result: DispatchResult) : EngineOutcome()
    data class AwaitingConfirmation(val challenge: ConfirmationChallenge) : EngineOutcome()
    data class Rejected(val reason: EngineRejection) : EngineOutcome()
    data class Cancelled(val token: String) : EngineOutcome()
}

private data class PendingConfirmation(
    val request: ActionRequest,
    val challenge: ConfirmationChallenge,
)

/**
 * Validation, confirmation, cancellation and dispatch coordinator.
 *
 * This class performs no Android calls and no shell execution. It is designed
 * to be driven by a future platform service through explicit typed adapters.
 */
class ActionEngine(
    private val policy: DaymatePolicy = DaymatePolicy.DEFAULT,
    private val capabilityStatus: CapabilityStatus,
    private val dispatcher: SafeActionDispatcher,
    private val tokenGenerator: ConfirmationTokenGenerator,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private val pending = LinkedHashMap<String, PendingConfirmation>()
    private val seenRequestKeys = HashSet<String>()
    private val auditEvents = mutableListOf<AuditEvent>()
    private var tokenSequence = 0L
    private var auditSequence = 0L

    fun submit(request: ActionRequest): EngineOutcome {
        val validation = ActionValidator.validate(request, policy)
        if (validation is ValidationResult.Invalid) {
            record(AuditDecision.REJECTED, AuditReason.INVALID_REQUEST, request.action.typeId)
            return EngineOutcome.Rejected(EngineRejection.INVALID_REQUEST)
        }

        if (request.idempotencyKey in seenRequestKeys) {
            record(AuditDecision.REJECTED, AuditReason.DUPLICATE_REQUEST, request.action.typeId)
            return EngineOutcome.Rejected(EngineRejection.DUPLICATE_REQUEST)
        }
        seenRequestKeys += request.idempotencyKey

        if (request.action is CancelAction) {
            return cancel(request.action.token, request.requester)
        }

        val missingCapabilities = ActionValidator.requiredCapabilities(request.action)
            .filterNot { capabilityStatus.grants(request.requester, it) }
        if (missingCapabilities.isNotEmpty()) {
            record(AuditDecision.REJECTED, AuditReason.MISSING_CAPABILITY, request.action.typeId)
            return EngineOutcome.Rejected(EngineRejection.MISSING_CAPABILITY)
        }

        if (ActionValidator.requiresConfirmation(request.action, policy)) {
            tokenSequence++
            val token = tokenGenerator.next(request, tokenSequence)
            if (token.isBlank() || token in pending) {
                record(AuditDecision.REJECTED, AuditReason.DUPLICATE_TOKEN, request.action.typeId)
                return EngineOutcome.Rejected(EngineRejection.DUPLICATE_TOKEN)
            }

            val challenge = ConfirmationChallenge(
                token = token,
                prompt = ActionValidator.confirmationPrompt(request.action),
                actionType = request.action.typeId,
                expiresAtMillis = clock() + policy.confirmationTimeoutMillis,
            )
            pending[token] = PendingConfirmation(request, challenge)
            record(AuditDecision.AWAITING_CONFIRMATION, AuditReason.NONE, request.action.typeId)
            return EngineOutcome.AwaitingConfirmation(challenge)
        }

        return dispatch(request)
    }

    fun confirm(response: ConfirmationResponse): EngineOutcome {
        if (response.requester.type !in policy.confirmationRequesterTypes) {
            record(AuditDecision.REJECTED, AuditReason.INVALID_CONFIRMER, "confirmation")
            return EngineOutcome.Rejected(EngineRejection.INVALID_CONFIRMER)
        }

        val entry = pending[response.token]
        if (entry == null) {
            record(AuditDecision.REJECTED, AuditReason.INVALID_CONFIRMATION, "confirmation")
            return EngineOutcome.Rejected(EngineRejection.INVALID_CONFIRMATION)
        }

        if (clock() > entry.challenge.expiresAtMillis) {
            pending.remove(response.token)
            record(AuditDecision.EXPIRED, AuditReason.EXPIRED_CONFIRMATION, entry.request.action.typeId)
            return EngineOutcome.Rejected(EngineRejection.EXPIRED_CONFIRMATION)
        }

        pending.remove(response.token)
        if (!response.approved) {
            record(AuditDecision.CANCELLED, AuditReason.CANCELLED_BY_USER, entry.request.action.typeId)
            return EngineOutcome.Cancelled(response.token)
        }

        return dispatch(entry.request)
    }

    fun cancel(token: String, requester: Requester): EngineOutcome {
        if (requester.type !in policy.confirmationRequesterTypes) {
            record(AuditDecision.REJECTED, AuditReason.INVALID_CONFIRMER, "cancel")
            return EngineOutcome.Rejected(EngineRejection.INVALID_CONFIRMER)
        }

        val removed = pending.remove(token)
        if (removed == null) {
            record(AuditDecision.REJECTED, AuditReason.INVALID_CONFIRMATION, "cancel")
            return EngineOutcome.Rejected(EngineRejection.INVALID_CONFIRMATION)
        }

        record(AuditDecision.CANCELLED, AuditReason.CANCELLED_BY_USER, removed.request.action.typeId)
        return EngineOutcome.Cancelled(token)
    }

    fun pendingCount(): Int = pending.size

    fun auditSnapshot(): List<AuditEvent> = auditEvents.toList()

    private fun dispatch(request: ActionRequest): EngineOutcome {
        val context = DispatchContext(
            requestId = request.idempotencyKey,
            requester = request.requester,
            languageTag = request.languageTag,
        )
        val result = dispatcher.dispatch(request.action, context)
        val decision = when (result) {
            is DispatchResult.Success -> AuditDecision.DISPATCH_SUCCEEDED
            is DispatchResult.Failure -> AuditDecision.DISPATCH_FAILED
        }
        val reason = when (result) {
            is DispatchResult.Success -> AuditReason.NONE
            is DispatchResult.Failure -> AuditReason.HANDLER_FAILED
        }
        record(decision, reason, request.action.typeId)
        return EngineOutcome.Dispatched(request.action.typeId, result)
    }

    private fun record(decision: AuditDecision, reason: AuditReason, actionType: String) {
        auditSequence++
        auditEvents += AuditEvent(
            sequence = auditSequence,
            timestampMillis = clock(),
            actionType = actionType,
            decision = decision,
            reason = reason,
        )
    }
}

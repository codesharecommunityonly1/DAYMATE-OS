package com.daymate.core

sealed class CoreOutcome {
    data class Dispatched(val result: ActionResult) : CoreOutcome()
    data class AwaitingConfirmation(val confirmation: UserConfirmation) : CoreOutcome()
    data class Rejected(
        val error: ActionError,
        val issues: List<ValidationIssue> = emptyList(),
    ) : CoreOutcome()

    data class Cancelled(val token: String) : CoreOutcome()
}

/**
 * Phase 1 facade joining registry, validation, safety, context and dispatch.
 *
 * This is a local library. It does not bind Android APIs, start services or
 * execute shell commands. Platform code must supply capability checks,
 * confirmation UI and typed action handlers at the integration boundary.
 */
class DaymateCore(
    val registry: ActionRegistry = DefaultActionRegistry.create(),
    val policy: CorePolicy = CorePolicy.DEFAULT,
    private val capabilities: CapabilityProvider,
    private val tokenGenerator: ConfirmationTokenGenerator,
    val receiptAuthority: ValidationReceiptAuthority = InMemoryValidationReceiptAuthority(),
    val confirmationAuthority: ConfirmationAuthority = InMemoryConfirmationAuthority(tokenGenerator),
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    val contextManager: ContextManager = ContextManager(clock = clock)
    private val safety = SafetyController(policy, confirmationAuthority, clock)
    private val dispatcher = ActionDispatcher(clock, receiptAuthority)

    init {
        contextManager.startSession("local-session", "en")
    }

    fun registerHandler(handler: ActionHandler): ActionHandler = dispatcher.registerHandler(handler)

    fun submit(action: DaymateAction): CoreOutcome {
        expirePending()

        markStatus(action.requestId, ActionStatus.CREATED)
        val validation = ActionValidator.validate(action, registry, policy, capabilities, clock(), receiptAuthority)
        if (validation is ValidationResult.Invalid) {
            forceStatus(action.requestId, ActionStatus.REJECTED)
            return CoreOutcome.Rejected(
                error = ActionError(ActionErrorCode.VALIDATION_FAILED, "action did not pass validation"),
                issues = validation.issues,
            )
        }

        val receipt = (validation as ValidationResult.Valid).receipt
        markStatus(action.requestId, ActionStatus.VALIDATED)

        if (action.typeId == DaymateActionTypes.CANCEL) {
            val token = (action.parameters as CancelParameters).token
            return cancel(token, action.requester)
        }

        val definition = registry.requireDefinition(action.typeId)
        return when (val decision = safety.evaluate(action, definition, receipt)) {
            is SafetyDecision.Allow -> dispatchNow(action, decision.receipt)
            is SafetyDecision.RequireConfirmation -> {
                markStatus(action.requestId, ActionStatus.AWAITING_CONFIRMATION)
                contextManager.setPending(action, decision.confirmation)
                CoreOutcome.AwaitingConfirmation(decision.confirmation)
            }

            is SafetyDecision.Reject -> {
                forceStatus(action.requestId, ActionStatus.REJECTED)
                contextManager.clearPending()
                CoreOutcome.Rejected(decision.error)
            }

            is SafetyDecision.Cancel -> CoreOutcome.Cancelled(decision.token)
        }
    }

    fun confirm(token: String, approved: Boolean, requester: Requester): CoreOutcome {
        val pending = safety.pendingRequest(token)
            ?: return CoreOutcome.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMATION, "confirmation token is not pending"),
            )

        val definition = registry.requireDefinition(pending.action.typeId)
        val response = ConfirmationResponse(token, approved, requester)
        return when (val decision = safety.evaluate(pending.action, definition, pending.receipt, response)) {
            is SafetyDecision.Reject -> {
                if (decision.error.code in NON_ACTION_REJECTIONS) {
                    CoreOutcome.Rejected(decision.error)
                } else {
                    applyDecision(pending.action, decision)
                }
            }

            else -> applyDecision(pending.action, decision)
        }
    }

    fun cancel(token: String, requester: Requester): CoreOutcome {
        val pending = safety.pendingRequest(token)
        val decision = safety.cancel(token, requester)
        val action = pending?.action
        return when (decision) {
            is SafetyDecision.Cancel -> {
                if (action != null) markStatus(action.requestId, ActionStatus.CANCELLED)
                contextManager.markResolved(ConfirmationState.CANCELLED)
                CoreOutcome.Cancelled(decision.token)
            }

            is SafetyDecision.Reject -> {
                if (decision.error.code !in NON_ACTION_REJECTIONS) {
                    if (action != null) forceStatus(action.requestId, ActionStatus.REJECTED)
                    contextManager.clearPending()
                }
                CoreOutcome.Rejected(decision.error)
            }

            else -> CoreOutcome.Rejected(
                ActionError(ActionErrorCode.INVALID_CONFIRMATION, "unexpected cancellation outcome"),
            )
        }
    }

    fun expirePending(): List<String> {
        val now = clock()
        val tokenToRequest = safety.pendingTokens().mapNotNull { token ->
            safety.pendingRequest(token)?.action?.requestId?.let { token to it }
        }.toMap()
        val expired = safety.expire(now)
        expired.forEach { token ->
            tokenToRequest[token]?.let { forceStatus(it, ActionStatus.EXPIRED) }
        }
        if (contextManager.expirePending(now) && expired.isEmpty()) {
            contextManager.clearPending()
        }
        return expired
    }

    fun status(requestId: String): ActionStatus? = dispatcher.status(requestId)

    fun statusSnapshot(): Map<String, ActionStatus> = dispatcher.statusSnapshot()

    private fun applyDecision(action: DaymateAction, decision: SafetyDecision): CoreOutcome =
        when (decision) {
            is SafetyDecision.Allow -> {
                contextManager.markResolved(ConfirmationState.APPROVED)
                dispatchNow(action, decision.receipt)
            }

            is SafetyDecision.RequireConfirmation -> {
                markStatus(action.requestId, ActionStatus.AWAITING_CONFIRMATION)
                contextManager.setPending(action, decision.confirmation)
                CoreOutcome.AwaitingConfirmation(decision.confirmation)
            }

            is SafetyDecision.Reject -> {
                val status = if (decision.error.code == ActionErrorCode.EXPIRED_CONFIRMATION) {
                    ActionStatus.EXPIRED
                } else {
                    ActionStatus.REJECTED
                }
                forceStatus(action.requestId, status)
                contextManager.clearPending()
                CoreOutcome.Rejected(decision.error)
            }

            is SafetyDecision.Cancel -> {
                markStatus(action.requestId, ActionStatus.CANCELLED)
                contextManager.markResolved(ConfirmationState.CANCELLED)
                CoreOutcome.Cancelled(decision.token)
            }
        }

    private fun dispatchNow(action: DaymateAction, receipt: ValidationReceipt): CoreOutcome {
        val session = contextManager.currentSession()
        val context = ExecutionContext(
            sessionId = session?.sessionId ?: "local-session",
            requestId = action.requestId,
            languageTag = action.languageTag,
            requester = action.requester,
            startedAtMillis = clock(),
        )
        return CoreOutcome.Dispatched(dispatcher.dispatch(action, context, receipt, registry))
    }

    private fun markStatus(requestId: String, status: ActionStatus) {
        if (dispatcher.status(requestId) !in TERMINAL_STATUSES) {
            dispatcher.recordStatus(requestId, status)
        }
    }

    private fun forceStatus(requestId: String, status: ActionStatus) {
        dispatcher.recordStatus(requestId, status)
    }

    companion object {
        private val NON_ACTION_REJECTIONS = setOf(
            ActionErrorCode.INVALID_CONFIRMATION,
            ActionErrorCode.INVALID_CONFIRMER,
        )

        private val TERMINAL_STATUSES = setOf(
            ActionStatus.SUCCEEDED,
            ActionStatus.FAILED,
            ActionStatus.CANCELLED,
            ActionStatus.REJECTED,
            ActionStatus.EXPIRED,
        )
    }
}

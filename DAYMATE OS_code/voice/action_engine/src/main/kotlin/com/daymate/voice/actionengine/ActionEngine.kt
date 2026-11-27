package com.daymate.voice.actionengine

import com.daymate.voice.planner.PlannedAction

/**
 * Proof that trusted core validation accepted one specific typed action.
 *
 * The voice boundary uses the canonical core receipt type so there is only one
 * receipt model. This module cannot issue one; it only consumes a receipt
 * through the injected authority.
 */
typealias ValidatedActionReceipt = com.daymate.core.ValidationReceipt

/**
 * Fail-closed authority boundary for receipt validation.
 *
 * A platform layer must implement this with its trusted core validation state.
 * The default implementation denies every receipt, so this module cannot
 * authorize an action by itself.
 */
interface ValidationReceiptAuthority {
    fun consume(
        receipt: ValidatedActionReceipt,
        requestId: String,
        actionTypeId: String,
        nowMillis: Long,
    ): Boolean
}

object DenyAllValidationReceiptAuthority : ValidationReceiptAuthority {
    override fun consume(
        receipt: ValidatedActionReceipt,
        requestId: String,
        actionTypeId: String,
        nowMillis: Long,
    ): Boolean = false
}

data class ActionEnvelope(
    val requestId: String,
    val plan: PlannedAction,
    val validationReceipt: ValidatedActionReceipt,
)

sealed class ActionExecutionResult {
    data class Success(val summary: String) : ActionExecutionResult()
    data class Rejected(val reason: String) : ActionExecutionResult()
    data class Unavailable(val actionTypeId: String) : ActionExecutionResult()
}

fun interface TypedActionHandler {
    fun execute(envelope: ActionEnvelope): ActionExecutionResult
}

/**
 * Typed action execution boundary.
 *
 * This engine never interprets strings as commands. A handler must be
 * registered for an exact action type id, and every call must carry a receipt
 * that the injected authority confirms was issued by trusted core validation.
 */
class VoiceActionEngine(
    private val receiptAuthority: ValidationReceiptAuthority = DenyAllValidationReceiptAuthority,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private val handlers = LinkedHashMap<String, TypedActionHandler>()

    fun register(actionTypeId: String, handler: TypedActionHandler): Boolean {
        if (actionTypeId.isBlank() || handlers.containsKey(actionTypeId)) return false
        handlers[actionTypeId] = handler
        return true
    }

    fun execute(envelope: ActionEnvelope): ActionExecutionResult {
        val receipt = envelope.validationReceipt
        val nowMillis = clock()

        if (envelope.requestId.isBlank() ||
            receipt.receiptId.isBlank() ||
            receipt.requestId.isBlank() ||
            receipt.actionTypeId.isBlank() ||
            receipt.issuerId.isBlank()
        ) {
            return ActionExecutionResult.Rejected("missing request or validation receipt")
        }
        if (receipt.requestId != envelope.requestId ||
            receipt.actionTypeId != envelope.plan.actionTypeId
        ) {
            return ActionExecutionResult.Rejected("validation receipt mismatch")
        }
        if (nowMillis > receipt.expiresAtMillis) {
            return ActionExecutionResult.Rejected("validation receipt expired")
        }

        val handler = handlers[envelope.plan.actionTypeId]
            ?: return ActionExecutionResult.Unavailable(envelope.plan.actionTypeId)

        if (!receiptAuthority.consume(
                receipt,
                envelope.requestId,
                envelope.plan.actionTypeId,
                nowMillis,
            )
        ) {
            return ActionExecutionResult.Rejected("receipt was not issued by trusted core validation")
        }
        return handler.execute(envelope)
    }

    fun supportedActionTypes(): Set<String> = handlers.keys.toSet()
}

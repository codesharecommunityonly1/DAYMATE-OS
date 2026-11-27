package com.daymate.core

/** Explicit platform-facing execution boundary. Implementations use Android APIs, never shell text. */
interface ActionHandler {
    val typeId: String
    fun handle(action: DaymateAction, context: ExecutionContext): ActionResult
}

class DuplicateHandlerRegistrationException(typeId: String) :
    IllegalArgumentException("handler for action '$typeId' is already registered")

/**
 * Executes only validated actions through registered typed handlers and an
 * injected receipt authority.
 *
 * There is no command string, reflection hook, script path or process launcher
 * in this dispatcher. A future platform layer supplies handlers that call
 * explicit Android APIs after their own permission checks.
 */
class ActionDispatcher(
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val receiptAuthority: ValidationReceiptAuthority = DenyAllValidationReceiptAuthority,
) {
    private val handlers = LinkedHashMap<String, ActionHandler>()
    private val statuses = LinkedHashMap<String, ActionStatus>()

    fun registerHandler(handler: ActionHandler): ActionHandler {
        require(handler.typeId.isNotBlank()) { "handler type id must not be blank" }
        if (handlers.containsKey(handler.typeId)) {
            throw DuplicateHandlerRegistrationException(handler.typeId)
        }
        handlers[handler.typeId] = handler
        return handler
    }

    fun dispatch(
        action: DaymateAction,
        context: ExecutionContext,
        receipt: ValidationReceipt,
        registry: ActionRegistry,
    ): ActionResult {
        if (receipt.requestId != action.requestId || receipt.actionTypeId != action.typeId) {
            return failure(action, ActionErrorCode.VALIDATION_MISMATCH, "validation receipt does not match action")
        }
        if (registry.find(action.typeId) == null) {
            return failure(action, ActionErrorCode.UNSUPPORTED_ACTION, "action type is not registered")
        }
        if (statuses[action.requestId] in TERMINAL_STATUSES) {
            return failure(action, ActionErrorCode.DUPLICATE_DISPATCH, "request has already been dispatched")
        }
        val handler = handlers[action.typeId]
            ?: return failure(action, ActionErrorCode.NO_HANDLER, "no handler is registered for this action")

        if (!receiptAuthority.consume(receipt, action, clock())) {
            return failure(action, ActionErrorCode.INVALID_RECEIPT, "receipt was not issued by the canonical core")
        }

        statuses[action.requestId] = ActionStatus.RUNNING
        val result = try {
            handler.handle(action, context).copy(receipt = receipt)
        } catch (error: Exception) {
            ActionResult(
                requestId = action.requestId,
                actionTypeId = action.typeId,
                status = ActionStatus.FAILED,
                completedAtMillis = clock(),
                error = ActionError(ActionErrorCode.HANDLER_ERROR, "registered handler failed"),
                receipt = receipt,
            )
        }
        statuses[action.requestId] = result.status
        return result
    }

    fun status(requestId: String): ActionStatus? = statuses[requestId]

    fun statusSnapshot(): Map<String, ActionStatus> = statuses.toMap()

    fun recordStatus(requestId: String, status: ActionStatus) {
        statuses[requestId] = status
    }

    private fun failure(
        action: DaymateAction,
        code: ActionErrorCode,
        safeMessage: String,
    ): ActionResult {
        if (statuses[action.requestId] !in TERMINAL_STATUSES) {
            statuses[action.requestId] = ActionStatus.FAILED
        }
        return ActionResult(
            requestId = action.requestId,
            actionTypeId = action.typeId,
            status = ActionStatus.FAILED,
            completedAtMillis = clock(),
            error = ActionError(code, safeMessage),
        )
    }

    companion object {
        private val TERMINAL_STATUSES = setOf(
            ActionStatus.SUCCEEDED,
            ActionStatus.FAILED,
            ActionStatus.CANCELLED,
            ActionStatus.REJECTED,
            ActionStatus.EXPIRED,
        )
    }
}

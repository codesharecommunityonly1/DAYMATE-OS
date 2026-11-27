package com.daymate.core

/**
 * Handler adapter that exposes only the declared parameter type to platform code.
 *
 * The adapter re-checks the parameter kind at the handler boundary. A mismatch
 * produces a payload-free failure and never invokes the typed callback.
 */
class TypedActionHandler<T : ActionParameters>(
    override val typeId: String,
    private val parameterKind: ParameterKind,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val execute: (T, ExecutionContext) -> ActionResult,
) : ActionHandler {
    override fun handle(action: DaymateAction, context: ExecutionContext): ActionResult {
        if (!parameterKind.matches(action.parameters)) {
            return ActionResult(
                requestId = action.requestId,
                actionTypeId = action.typeId,
                status = ActionStatus.FAILED,
                completedAtMillis = clock(),
                error = ActionError(ActionErrorCode.VALIDATION_MISMATCH, "handler parameter type mismatch"),
            )
        }
        @Suppress("UNCHECKED_CAST")
        val typed = action.parameters as T
        return execute(typed, context)
    }
}

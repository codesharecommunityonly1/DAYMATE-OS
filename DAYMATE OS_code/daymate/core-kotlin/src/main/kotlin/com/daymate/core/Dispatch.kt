package com.daymate.reference.core

enum class DispatchFailureCode {
    NO_HANDLER,
    HANDLER_ERROR,
}

sealed class DispatchResult {
    data class Success(val actionType: String) : DispatchResult()
    data class Failure(val code: DispatchFailureCode, val message: String) : DispatchResult()
}

data class DispatchContext(
    val requestId: String,
    val requester: Requester,
    val languageTag: String,
)

/**
 * Boundary for executing a validated action.
 *
 * Implementations must map each [Action] to explicit, permission-checked Android
 * APIs. No implementation in this module executes a shell command.
 */
interface SafeActionDispatcher {
    fun dispatch(action: Action, context: DispatchContext): DispatchResult
}

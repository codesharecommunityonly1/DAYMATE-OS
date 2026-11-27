package com.daymate.reference.core

enum class AuditDecision {
    REJECTED,
    AWAITING_CONFIRMATION,
    CANCELLED,
    EXPIRED,
    DISPATCH_SUCCEEDED,
    DISPATCH_FAILED,
}

enum class AuditReason {
    NONE,
    INVALID_REQUEST,
    DUPLICATE_REQUEST,
    MISSING_CAPABILITY,
    DUPLICATE_TOKEN,
    INVALID_CONFIRMATION,
    EXPIRED_CONFIRMATION,
    INVALID_CONFIRMER,
    CANCELLED_BY_USER,
    HANDLER_FAILED,
}

/**
 * Payload-free audit record. It contains action type identifiers and decisions
 * only; no note text, reminder text, speech text or confirmation token is kept.
 */
data class AuditEvent(
    val sequence: Long,
    val timestampMillis: Long,
    val actionType: String,
    val decision: AuditDecision,
    val reason: AuditReason,
)

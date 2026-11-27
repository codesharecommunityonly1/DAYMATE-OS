package com.daymate.reference.core

/**
 * Non-secret correlation challenge for explicit confirmation.
 *
 * A real implementation must supply a secure token generator at the platform
 * boundary. The core never treats this identifier as an authentication secret.
 */
data class ConfirmationChallenge(
    val token: String,
    val prompt: String,
    val actionType: String,
    val expiresAtMillis: Long,
)

data class ConfirmationResponse(
    val token: String,
    val approved: Boolean,
    val requester: Requester,
)

interface ConfirmationTokenGenerator {
    fun next(request: ActionRequest, sequence: Long): String
}

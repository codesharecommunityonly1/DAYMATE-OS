package com.daymate.core

/** Supplies a non-secret correlation token. A platform layer may use a secure source. */
interface ConfirmationTokenGenerator {
    fun next(requestId: String, sequence: Long): String
}

data class PendingSafetyRequest(
    val action: DaymateAction,
    val receipt: ValidationReceipt,
    val confirmation: UserConfirmation,
)

sealed class SafetyDecision {
    data class Allow(val receipt: ValidationReceipt) : SafetyDecision()
    data class RequireConfirmation(val confirmation: UserConfirmation) : SafetyDecision()
    data class Reject(val error: ActionError) : SafetyDecision()
    data class Cancel(val token: String) : SafetyDecision()
}

/**
 * Risk classification and confirmation policy.
 *
 * Token issuance, request binding, expiry and one-time consumption are owned
 * by the injected [ConfirmationAuthority]. This controller never invents a
 * token and never accepts a caller-supplied receipt as authority.
 */
class SafetyController(
    private val policy: CorePolicy = CorePolicy.DEFAULT,
    private val confirmationAuthority: ConfirmationAuthority = DenyAllConfirmationAuthority,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    fun classify(definition: ActionDefinition): ActionRisk =
        if (definition.category in policy.dangerousCategories) ActionRisk.DANGEROUS else definition.risk

    fun evaluate(
        action: DaymateAction,
        definition: ActionDefinition,
        receipt: ValidationReceipt,
        response: ConfirmationResponse? = null,
    ): SafetyDecision {
        val risk = classify(definition)
        if (risk == ActionRisk.DANGEROUS || definition.category in policy.dangerousCategories) {
            return reject(ActionErrorCode.DANGEROUS_ACTION_REJECTED, "dangerous action is rejected by policy")
        }
        if (risk !in policy.confirmationRequiredRisks) {
            return SafetyDecision.Allow(receipt)
        }
        if (response == null) {
            return when (
                val issued = confirmationAuthority.issue(
                    action,
                    receipt,
                    clock(),
                    policy.confirmationTimeoutMillis,
                )
            ) {
                is ConfirmationIssue.Issued -> SafetyDecision.RequireConfirmation(issued.confirmation)
                is ConfirmationIssue.Rejected -> SafetyDecision.Reject(issued.error)
            }
        }
        if (response.requester.type !in policy.confirmationRequesterTypes) {
            return reject(ActionErrorCode.INVALID_CONFIRMER, "requester cannot confirm this action")
        }
        return when (
            val consumed = confirmationAuthority.consume(
                response.token,
                action,
                receipt,
                response,
                clock(),
            )
        ) {
            is ConfirmationConsumption.Accepted ->
                if (response.approved) {
                    SafetyDecision.Allow(consumed.receipt)
                } else {
                    SafetyDecision.Cancel(response.token)
                }

            is ConfirmationConsumption.Rejected -> SafetyDecision.Reject(consumed.error)
        }
    }

    fun cancel(token: String, requester: Requester): SafetyDecision {
        if (requester.type !in policy.confirmationRequesterTypes) {
            return reject(ActionErrorCode.INVALID_CONFIRMER, "requester cannot cancel this action")
        }
        return when (val cancelled = confirmationAuthority.cancel(token, requester, clock())) {
            is ConfirmationConsumption.Accepted -> SafetyDecision.Cancel(token)
            is ConfirmationConsumption.Rejected -> SafetyDecision.Reject(cancelled.error)
        }
    }

    fun pendingRequest(token: String): PendingSafetyRequest? =
        confirmationAuthority.find(token)?.let { record ->
            PendingSafetyRequest(record.action, record.receipt, record.confirmation)
        }

    fun pendingTokens(): Set<String> = confirmationAuthority.tokens()

    fun expire(nowMillis: Long): List<String> = confirmationAuthority.expire(nowMillis)

    private fun reject(code: ActionErrorCode, safeMessage: String): SafetyDecision =
        SafetyDecision.Reject(ActionError(code, safeMessage))
}

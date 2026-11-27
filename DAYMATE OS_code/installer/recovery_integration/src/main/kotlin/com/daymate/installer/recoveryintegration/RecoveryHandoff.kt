package com.daymate.installer.recoveryintegration

import com.daymate.recovery.RecoveryAction
import com.daymate.recovery.RecoveryActionPolicy

/** Contract for entering recovery after installation or update. */
data class RecoveryHandoff(
    val reason: String,
    val action: RecoveryAction,
    val updateVerified: Boolean,
    val confirmation: RecoveryConfirmation? = null,
) {
    init {
        require(reason.isNotBlank()) { "recovery reason must not be blank" }
    }
}

/** Non-secret authorization issued by a trusted confirmation flow. */
data class RecoveryConfirmation(
    val token: String,
    val action: RecoveryAction,
    val approved: Boolean,
) {
    init {
        require(token.isNotBlank()) { "recovery confirmation token must not be blank" }
    }
}

/**
 * Fail-closed boundary for validating a recovery confirmation.
 *
 * A platform layer must supply a verifier backed by its own confirmation
 * state. The default verifier denies every confirmation.
 */
interface RecoveryConfirmationVerifier {
    fun verify(confirmation: RecoveryConfirmation): Boolean
}

object DenyAllRecoveryConfirmationVerifier : RecoveryConfirmationVerifier {
    override fun verify(confirmation: RecoveryConfirmation): Boolean = false
}

object RecoveryHandoffPolicy {
    fun canProceed(
        handoff: RecoveryHandoff,
        verifier: RecoveryConfirmationVerifier = DenyAllRecoveryConfirmationVerifier,
    ): Boolean {
        if (!RecoveryActionPolicy.isAllowed(handoff.action, handoff.updateVerified)) {
            return false
        }

        val requiresConfirmation = handoff.action != RecoveryAction.REBOOT ||
            RecoveryActionPolicy.requiresConfirmation(handoff.action)
        if (!requiresConfirmation) return true

        val confirmation = handoff.confirmation ?: return false
        if (!confirmation.approved || confirmation.action != handoff.action) return false
        return verifier.verify(confirmation)
    }
}

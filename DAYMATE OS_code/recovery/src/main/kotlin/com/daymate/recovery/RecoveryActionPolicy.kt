package com.daymate.recovery

/** Recovery actions that a future platform layer may offer after confirmation. */
enum class RecoveryAction {
    REBOOT,
    WIPE_CACHE,
    FACTORY_RESET,
    APPLY_UPDATE,
}

object RecoveryActionPolicy {
    fun requiresConfirmation(action: RecoveryAction): Boolean = when (action) {
        RecoveryAction.REBOOT -> false
        RecoveryAction.WIPE_CACHE -> true
        RecoveryAction.FACTORY_RESET -> true
        RecoveryAction.APPLY_UPDATE -> true
    }

    fun isAllowed(action: RecoveryAction, updateVerified: Boolean): Boolean = when (action) {
        RecoveryAction.APPLY_UPDATE -> updateVerified
        else -> true
    }
}

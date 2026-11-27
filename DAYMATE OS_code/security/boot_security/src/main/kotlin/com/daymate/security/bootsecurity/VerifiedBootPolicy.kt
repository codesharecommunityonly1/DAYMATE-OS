package com.daymate.security.bootsecurity

enum class VerifiedBootState {
    GREEN,
    YELLOW,
    ORANGE,
    RED,
}

object VerifiedBootPolicy {
    fun isAcceptableForRelease(state: VerifiedBootState): Boolean = state == VerifiedBootState.GREEN

    fun describe(state: VerifiedBootState): String = when (state) {
        VerifiedBootState.GREEN -> "verified with device-owned key"
        VerifiedBootState.YELLOW -> "verified with user-installed key"
        VerifiedBootState.ORANGE -> "unverified"
        VerifiedBootState.RED -> "verification failed"
    }
}

package com.daymate.lockscreen

enum class LockState {
    UNLOCKED,
    LOCKED,
    ATTEMPTING,
    RECOVERY,
}

/**
 * Lock screen state machine.
 *
 * Authentication itself is delegated to Android's platform layer. No PIN,
 * password, biometric template or secret is stored here.
 */
class LockScreenPolicy(initial: LockState = LockState.LOCKED) {
    private var state = initial
    private var attempts = 0

    fun state(): LockState = state

    fun beginAttempt(): Boolean {
        if (state != LockState.LOCKED) return false
        state = LockState.ATTEMPTING
        attempts++
        return true
    }

    fun platformAuthenticationSucceeded(): Boolean {
        if (state != LockState.ATTEMPTING) return false
        state = LockState.UNLOCKED
        attempts = 0
        return true
    }

    fun platformAuthenticationFailed(): Boolean {
        if (state != LockState.ATTEMPTING) return false
        state = if (attempts >= MAX_ATTEMPTS) LockState.RECOVERY else LockState.LOCKED
        return true
    }

    fun lock() {
        state = LockState.LOCKED
    }

    fun isLockedOut(): Boolean = state == LockState.RECOVERY

    companion object {
        const val MAX_ATTEMPTS = 5
    }
}

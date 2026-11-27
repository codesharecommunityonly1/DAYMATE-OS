package com.daymate.installer.installation

enum class InstallState {
    DETECTING,
    CONFIRMING,
    VERIFYING,
    WRITING,
    CONFIGURING_BOOT,
    FINISHED,
    FAILED,
}

/** Installer state machine. It never performs disk I/O itself. */
class InstallStateMachine(initial: InstallState = InstallState.DETECTING) {
    private var state = initial

    fun state(): InstallState = state

    fun detected(): Boolean = transition(InstallState.CONFIRMING)

    fun confirmed(): Boolean = transition(InstallState.VERIFYING)

    fun imagesVerified(): Boolean = transition(InstallState.WRITING)

    fun partitionsWritten(): Boolean = transition(InstallState.CONFIGURING_BOOT)

    fun bootConfigured(): Boolean = transition(InstallState.FINISHED)

    fun fail(): Boolean = transition(InstallState.FAILED)

    fun reset() {
        state = InstallState.DETECTING
    }

    private fun transition(next: InstallState): Boolean {
        val allowed = when (state) {
            InstallState.DETECTING -> next == InstallState.CONFIRMING || next == InstallState.FAILED
            InstallState.CONFIRMING -> next == InstallState.VERIFYING || next == InstallState.FAILED
            InstallState.VERIFYING -> next == InstallState.WRITING || next == InstallState.FAILED
            InstallState.WRITING -> next == InstallState.CONFIGURING_BOOT || next == InstallState.FAILED
            InstallState.CONFIGURING_BOOT -> next == InstallState.FINISHED || next == InstallState.FAILED
            InstallState.FINISHED, InstallState.FAILED -> false
        }
        if (!allowed) return false
        state = next
        return true
    }
}

package com.daymate.voice.session

/** Voice session states. Push-to-talk is the only Phase 1 activation path. */
enum class VoiceSessionState {
    IDLE,
    LISTENING,
    TRANSCRIBING,
    PLANNING,
    AWAITING_CONFIRMATION,
    RESPONDING,
    COMPLETED,
    FAILED,
}

/** Explicit state machine without callbacks, threads or audio access. */
class VoiceSessionController {
    private var currentState: VoiceSessionState = VoiceSessionState.IDLE

    fun state(): VoiceSessionState = currentState

    fun startListening(): Boolean = transition(VoiceSessionState.LISTENING)

    fun transcriptReceived(): Boolean = transition(VoiceSessionState.TRANSCRIBING)

    fun planningStarted(): Boolean = transition(VoiceSessionState.PLANNING)

    fun confirmationRequested(): Boolean = transition(VoiceSessionState.AWAITING_CONFIRMATION)

    fun responseStarted(): Boolean = transition(VoiceSessionState.RESPONDING)

    fun complete(): Boolean = transition(VoiceSessionState.COMPLETED)

    fun fail(): Boolean = transition(VoiceSessionState.FAILED)

    fun reset() {
        currentState = VoiceSessionState.IDLE
    }

    private fun transition(next: VoiceSessionState): Boolean {
        val allowed = when (currentState) {
            VoiceSessionState.IDLE -> next == VoiceSessionState.LISTENING
            VoiceSessionState.LISTENING -> next == VoiceSessionState.TRANSCRIBING ||
                next == VoiceSessionState.FAILED
            VoiceSessionState.TRANSCRIBING -> next == VoiceSessionState.PLANNING ||
                next == VoiceSessionState.FAILED
            VoiceSessionState.PLANNING -> next == VoiceSessionState.AWAITING_CONFIRMATION ||
                next == VoiceSessionState.RESPONDING || next == VoiceSessionState.FAILED
            VoiceSessionState.AWAITING_CONFIRMATION -> next == VoiceSessionState.RESPONDING ||
                next == VoiceSessionState.FAILED
            VoiceSessionState.RESPONDING -> next == VoiceSessionState.COMPLETED ||
                next == VoiceSessionState.FAILED
            VoiceSessionState.COMPLETED, VoiceSessionState.FAILED -> next == VoiceSessionState.IDLE
        }
        if (!allowed) return false
        currentState = next
        return true
    }
}

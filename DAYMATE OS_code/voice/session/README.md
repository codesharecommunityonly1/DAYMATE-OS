# Voice session

The executable session state machine lives at
`voice/context/src/main/kotlin/com/daymate/voice/session/VoiceSessionController.kt`
so that it can be compiled with the conversation context module.

Phase 1 states are `IDLE`, `LISTENING`, `TRANSCRIBING`, `PLANNING`,
`AWAITING_CONFIRMATION`, `RESPONDING`, `COMPLETED` and `FAILED`. Push-to-talk is
the only entry into `LISTENING`. There are no threads, callbacks, audio handles
or action executions in the state machine.

A future Android voice service must map these states to a foreground service
with a visible microphone indicator and user-controlled stop action.

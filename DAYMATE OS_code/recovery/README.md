# Recovery

`src/main/kotlin/com/daymate/recovery/RecoveryActionPolicy.kt` records which
future recovery actions require confirmation and whether an update may be
applied. It does not implement recovery, flashing or wiping.

No recovery image is stored here. Recovery work is approval-gated and must
preserve user data unless the user explicitly confirms a destructive action.

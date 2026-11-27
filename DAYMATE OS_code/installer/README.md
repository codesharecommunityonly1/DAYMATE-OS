# Installer

`src/main/kotlin/com/daymate/installer/InstallPlan.kt` models a deterministic,
destructive-step-aware install plan. It performs no mounting, writing, erasing
or rebooting.

A future installer must require verified images, explicit user confirmation and
a testable rollback story before any platform code performs the destructive
step. Physical installation is outside Phase 1 approval.

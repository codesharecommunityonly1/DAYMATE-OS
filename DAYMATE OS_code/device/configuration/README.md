# Device configuration

`src/main/kotlin/com/daymate/device/configuration/DeviceProfile.kt` encodes the
frozen baseline as testable data: `daymate_x86_64`, x86_64, Android 16, API 36,
SPL `2025-12-05`, verified boot required.

This is a specification object, not an AOSP device makefile. A future platform
layer must translate it into real product variables and verify the resulting
build. The verifier rejects drift from the frozen baseline.

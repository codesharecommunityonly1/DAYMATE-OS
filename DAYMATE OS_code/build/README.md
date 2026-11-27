# Build and verification entry points

Run all local verifiers from the workspace root:

```powershell
python "DAYMATE OS_code\build\verify_all.py"
```

The aggregate script runs:

1. `tools/verify_system.py` — compiles 67 Kotlin sources and runs both the
   architecture and system test runners (`75 + 93 checks, 0 failures`).
2. `tools/verify_architecture.py` — compiles and tests the cross-subsystem
   Kotlin foundations (`architecture checks: 75, failures: 0`).
3. `tools/verify_daymate_core.py` — compiles and tests the Kotlin Phase 1 core
   (`31 checks, 0 failures`).
4. `tools/verify_kotlin_core.py` — regression test for the earlier Kotlin core
   (`31 checks, 0 failures`).
5. `tools/verify_core.py` — preserved Rust core self-test
   (`14 checks, 0 failures`).

All scripts use already-cached compilers and offline test runners. They do not
run Gradle plugin resolution, download dependencies, build AOSP, compile a
kernel, or require an Android SDK.

# System tests

`src/main/kotlin/com/daymate/architecture/tests/SystemTestRunner.kt` is the executable system-level foundation test for platform-neutral models and policies. It runs as part of `tools/verify_system.py` and currently reports `93 checks, 0 failures`.

It does not test a running Android system. Real system tests must be added under AOSP with Tradefed/CTS and executed on Cuttlefish once a Linux/KVM host is approved.

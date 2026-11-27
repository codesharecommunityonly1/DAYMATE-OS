# Cross-subsystem tests

`src/main/kotlin/com/daymate/architecture/tests/ArchitectureTestRunner.kt`
exercises the platform-neutral foundations compiled by
`tools/verify_architecture.py`.

It verifies models, policies, voice state, deterministic heuristics and
explicit unavailable-engine behaviour. It does not claim to test Android
framework code, AOSP builds, models, audio hardware or boot images.

Current result: see `../documentation/BUILD_AND_TEST_REPORT.md`.

# Known issues and unresolved errors

## Blocking environment issues

- Host is Windows, not Linux; AOSP builds are not supported here.
- RAM and free disk are below the documented AOSP build guidance.
- `repo`, Android SDK tools, KVM and an Android device are absent.
- Gradle cannot resolve Kotlin plugin metadata offline; cached-compiler verifiers are used.

## Product issues

- No AOSP checkout, so no `Android.bp` or product makefile can be validated.
- No real Android applications are installed; app code is platform-neutral logic only.
- No real ASR/TTS/wake-word engine or model is present; deterministic helpers are not speech intelligence.
- No boot image, recovery image or ISO exists.
- Installer and recovery cannot be tested without a disposable target.
- Desktop windowing and multi-display behaviour are untested; no fake windowing layer was created.

## Test limitations

- Platform tests, CTS, VTS and instrumentation cannot run.
- Audio capture, microphone permission, package installation and settings UI cannot be exercised.
- Performance targets remain provisional and unmeasured.

## Resolved during this increment

- `IsoBuildPlan.missingRequired()` returned a set where a list was required; changed to sorted list.
- Sealed-class variants were referenced through their object instead of the sealed type in tests; corrected imports and references.
- A restriction in `MountPlan` threw during a test that expected a boolean result; the test now asserts the constructor guard directly.
- ISO rename detection test used `throws` although the model returns a boolean; changed to a direct assertion.

No reproducible local Kotlin/Rust check currently fails. See `BUILD_AND_TEST_REPORT.md` for exact results.

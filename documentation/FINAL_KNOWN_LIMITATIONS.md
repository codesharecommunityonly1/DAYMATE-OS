# FINAL_KNOWN_LIMITATIONS.md

**Date:** 2026-11-27  
**Status:** `IMPLEMENTED BUT NOT FULLY VERIFIED`

This document records the limitations that remain after the platform-neutral A1–A5 and B1–B5 work. It is written to prevent a passing offline verifier from being read as an Android, boot, ISO, voice-engine or hardware result.

## 1. Platform limitations

- No AOSP source checkout exists; no `repo sync` was performed.
- No Android app, APK, service, Binder/AIDL interface, `Android.bp`, SystemUI contribution, overlay, default permission or product makefile was created.
- No Android runtime security, permission grant, SELinux enforcing behavior, keystore, verified boot or recovery behavior was tested.
- No Cuttlefish instance was launched and no custom PC boot image was built.
- No ISO was created or modified; the Android 9 reference ISO is unchanged.
- No physical hardware, firmware, driver, GPU, audio, Wi-Fi or installer compatibility was verified.

Status labels for these areas are `BLOCKED BY ENVIRONMENT` or `BLOCKED BY APPROVAL` as itemized in `FINAL_HARDWARE_COMPATIBILITY.md` and `FINAL_SECURITY_REPORT.md`.

## 2. Canonical core limitations

- The core is Kotlin/JVM platform-neutral logic, not an Android module.
- `CapabilityProvider`, `ConfirmationTokenGenerator`, `ActionHandler` and receipt authorities are injected test/integration boundaries. Real implementations are not supplied.
- Confirmation tokens are correlation identifiers, not secrets; no secure token source exists here.
- Context is in-memory only; no database, disk store, backup or cloud sync exists.
- `SET_SYSTEM_SETTING` is registered for discovery but always rejected by policy.
- `NAVIGATE_SETTINGS` opens a destination only; it cannot change a device setting.
- Strict configuration parsing does not read or persist files and does not verify signatures.
- The preserved `core-kotlin` reference implementation is not the canonical runtime core.

## 3. Voice limitations

- No microphone, speaker, audio file, ASR engine, TTS engine, wake-word model, language model or NLU model is included.
- The unavailable ASR/TTS adapters are intentional; they do not transcribe or synthesize anything.
- Fixed-transcript adapters used in tests are test-only and do not prove speech recognition.
- Language detection is a deterministic script/token heuristic, not a trained language identifier.
- The rule-based intent parser handles a small fixture set. It is not general multilingual understanding.
- Hinglish is represented by romanised command fixtures and maps to supported `en`/`en-IN` language tags for policy; it does not add a separate runtime language tag.
- Confidence values are deterministic constants for fixtures, not calibrated model probabilities.
- Wake word is disabled by default and remains `NOT IMPLEMENTED` as a real engine.
- Voice confirmation is a deterministic bridge state; real spoken or touch UI is not implemented.
- No audio or transcript is retained by the default policy, but there is no persistent privacy audit sink.

## 4. Verification limitations

- Gradle offline execution is `BLOCKED BY ENVIRONMENT` because the Kotlin plugin marker cannot be resolved from the local cache.
- Standard Windows `cargo test` libtest is `BLOCKED BY ENVIRONMENT`; the custom offline self-test is the supported path.
- Offline verifier success proves compilation and deterministic behavior of present source only.
- No fuzzing, property-based testing, sanitizer run, coverage measurement, benchmark, CTS/VTS or instrumentation was performed.
- No dependency download, license inclusion or third-party binary validation occurred in this increment.

## 5. Security and release limitations

- No signing key, keystore, certificate, Secure Boot key, test-key or credential was created.
- No release artifact was packaged, published or pushed.
- GPL-family voice components and model licenses remain `BLOCKED BY APPROVAL`.
- No final NOTICE/license manifest for a shipped image exists because there is no shipped image.
- No update channel, rollback policy or signed-release verification path exists.

## 6. Documentation limitations

- Older status documents in the repository still describe earlier counts or earlier pauses. The eight `FINAL_*` reports in this directory are authoritative for the current increment.
- Architecture diagrams describe present local layers and future integration boundaries; they must not be read as deployed system diagrams.
- Build commands for future AOSP/Cuttlefish work are explicitly marked as not executed.

## 7. Practical consequence

The repository is a verified platform-neutral foundation and integration plan. It is `IMPLEMENTED BUT NOT FULLY VERIFIED` as a product. It must not be represented as a bootable DAYMATE OS, an Android 16-compatible device build, a validated ISO or an offline voice product until the gated platform work and real tests are completed.

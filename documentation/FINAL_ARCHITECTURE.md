# FINAL_ARCHITECTURE.md

**Date:** 2026-11-27  
**Status:** `COMPLETE AND VERIFIED` for the platform-neutral architecture; `NOT IMPLEMENTED` for the Android runtime layers described as future integration points.

This document describes the architecture that actually exists in `DAYMATE OS_code`. It is a Kotlin/JVM and Python-tooling architecture with explicit boundaries to a future Android 16 integration. It does not describe a running Android service or OS.

## 1. Frozen platform baseline

The following baseline is recorded for future authorized platform work only:

- Android 16 AOSP, tag `android-16.0.0_r4`, ref `refs/tags/android-16.0.0_r4`.
- Build `BP4A.251205.006`, API 36, SPL `2025-12-05`.
- Kernel family `android16-6.12`, target architecture `x86_64`.
- Cuttlefish x86_64 is the first validation target; a custom `daymate_x86_64` PC product and ISO are later gates.

No source from that baseline has been synced into the workspace.

## 2. Layer map

| Layer | Canonical location | Status | Boundary |
|---|---|---|---|
| Canonical typed core | `daymate/core/src/main/kotlin/com/daymate/core/` | `COMPLETE AND VERIFIED` | No Android API calls; no shell execution; no process launcher |
| Preserved reference core | `daymate/core-kotlin/` | `COMPLETE AND VERIFIED` | Reference only; namespace `com.daymate.reference.core` |
| Voice adapters and deterministic logic | `voice/audio`, `voice/asr`, `voice/tts`, `voice/language`, `voice/nlu`, `voice/planner`, `voice/safety`, `voice/session`, `voice/pipeline` | `COMPLETE AND VERIFIED` for contracts and deterministic logic | No microphone, speaker, engine, model or audio storage |
| Voice integration | `voice/integration/VoiceCoreBridge.kt` | `COMPLETE AND VERIFIED` for deterministic hand-off | No real executor; all actions re-enter the canonical core |
| Apps and shell/SystemUI models | `apps/`, `daymate/{shell,systemui,launcher,settings,services,accessibility,design}/` | `COMPLETE AND VERIFIED` as models | No APK, Android UI, lifecycle or permission enforcement |
| Device/kernel/security/build/recovery policies | `device/`, `kernel/`, `security/`, `installer/`, `recovery/`, `build/` | `COMPLETE AND VERIFIED` as policy models | No product makefile, SELinux policy, boot asset, image or disk operation |
| Verification tooling | `tools/`, `build/verify_all.py` | `COMPLETE AND VERIFIED` for offline checks | Does not verify Android behavior or hardware |

## 3. Canonical core architecture

The canonical core is a closed, typed decision and dispatch pipeline. It has no natural-language interpreter and no command string surface.

```text
DaymateAction
  -> ActionRegistry (known type, category, parameter kind, capability, risk)
  -> ActionValidator (typed params, bounds, allow-lists, permissions)
  -> ValidationReceiptAuthority.issue (canonical, expiring, one action)
  -> SafetyController (risk; confirmation authority for moderate/high risk)
  -> ActionDispatcher (registry check; receipt consumed exactly once)
  -> registered ActionHandler / TypedActionHandler<T>
  -> ActionResult + ActionStatus
```

### Trust authorities

`ValidationReceiptAuthority` is the only receipt issuer. `DenyAllValidationReceiptAuthority` is the default for adapters and returns no trust. `InMemoryValidationReceiptAuthority` records the exact action, expiry and consumption state. Dispatch rejects a receipt that is unknown, forged, mismatched, expired or reused.

`ConfirmationAuthority` is the only confirmation issuer/consumer. `DenyAllConfirmationAuthority` is the default. `InMemoryConfirmationAuthority` binds a token to one request, action, requester and receipt, enforces timeout and one-time consumption, and exposes cancellation and expiry. `SafetyController` no longer invents pending actions or accepts caller-supplied confirmations.

### Configuration

`CoreConfiguration` is immutable and schema-versioned. `CoreConfigParser` accepts only a closed set of typed keys, rejects unknown keys, wrong types, unsupported enum values, duplicate values, malformed JSON and unsupported schema versions. `CoreConfigurationStore` replaces the active snapshot only after validation, preserving the last good snapshot on failure.

### Settings navigation

`NAVIGATE_SETTINGS` is a low-risk typed action carrying `SettingsDestination`. It is distinct from `SET_SYSTEM_SETTING`, which remains registered for discovery but is rejected by the canonical safety policy. Voice can request settings navigation but cannot mutate settings through the typed core.

## 4. Voice architecture

The voice path is deterministic and push-to-talk first. Local wake word is second and disabled unless explicitly enabled by policy. All engine boundaries are adapters; the repository contains no speech model.

```text
AudioFrame
  -> activation policy (PTT default; wake word opt-in)
  -> privacy policy (local-only; no audio/transcript retention)
  -> SpeechRecognitionAdapter (unavailable by default)
  -> LanguageDetector (en / en-IN / hi / hi-IN; Devanagari, token, Hinglish heuristics)
  -> RuleBasedIntentParser (typed Intent + slots + confidence)
  -> VoiceSafetyGate (language, confidence, slot, unsafe-token and intent policy)
  -> ActionPlanner (canonical action id + closed parameters)
  -> VoiceCoreBridge (typed action mapping)
  -> DaymateCore (validation, receipt, confirmation, dispatch)
```

`VoicePipelineResult` now carries the `Intent` and `VoiceSafetyDecision` as well as the planned action and reason. When ASR is unavailable, the pipeline returns an explicit unavailable result and fails the session; it never fabricates a transcript.

`VoiceCoreBridge` refuses settings mutation, malformed request IDs, unknown planner actions, disallowed packages and unsupported destinations. Voice cannot confirm its own consequential actions: `VoiceCoreBridge.confirm` requires a touch or system requester and consumes its token once. A reminder that needs core confirmation is submitted to `DaymateCore` after explicit touch approval.

## 5. Reference implementation boundary

`DAYMATE OS_code/daymate/core-kotlin` is preserved as a reference implementation, not as the canonical runtime core. Its package namespace is `com.daymate.reference.core`, its tests are `com.daymate.reference.core.tests`, and `tools/verify_kotlin_core.py` runs that main class. It remains useful as an independent check of the original typed-boundary design. No code was deleted from the Rust core that shares `daymate/core`.

## 6. Future Android integration boundary

Inside an authorized AOSP checkout only, a platform layer must supply:

1. Real bound/foreground services and Binder/AIDL contracts.
2. Android permission checks and capability providers; the local `CapabilityProvider` is a test boundary.
3. A secure confirmation token source and real confirmation UI.
4. Permission-checked `ActionHandler` implementations using Android APIs, never shell text or process launchers.
5. Real audio capture/render adapters, approved local ASR/TTS engines and licensed models.
6. Product makefiles, SELinux policy, overlays, kernel fragments, boot assets and ISO assembly for the frozen x86_64 baseline.
7. Verified boot, keystore and signing material only after explicit approval.

None of those items exist in this repository, and none is claimed as verified.

## 7. Verification boundary

`python "DAYMATE OS_code\build\verify_all.py"` compiles and runs deterministic local checks. Passing results establish source compilation, offline behavior of the present models and fail-closed policy behavior only. They do not establish Android runtime security, boot, ISO creation, voice-engine behavior, driver or hardware compatibility.

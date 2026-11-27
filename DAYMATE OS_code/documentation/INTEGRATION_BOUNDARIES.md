# DAYMATE OS integration boundaries

This document records where the current repository code ends and where a future,
authorized platform integration must begin. It exists to prevent platform-neutral
models from being mistaken for running Android services.

## Frozen baseline

- Android 16 AOSP, tag `android-16.0.0_r4`, build `BP4A.251205.006`.
- API 36, security patch level `2025-12-05`, kernel family `android16-6.12`.
- Target architecture: `x86_64`; Cuttlefish validation first.
- No AOSP checkout, Android SDK, `adb`, `fastboot`, Linux/KVM host, signing keys,
  model files or firmware are present in this repository.

## What is implemented now

All current source is platform-neutral Kotlin or Python tooling:

| Area | Status | Boundary |
|---|---|---|
| `daymate/core` | Built and tested | No Android API calls; typed actions only |
| `daymate/core` trust authorities and strict configuration | Built and tested | Receipts/confirmations are canonical; deny-all defaults; no file persistence |
| `daymate/shell`, `launcher`, `systemui`, `settings`, `services`, `accessibility`, `design` | Models and integration contracts | Future Android modules must supply real UI, lifecycle and permissions |
| `voice/*` | Adapters, deterministic heuristics, session state, safety gate | No microphone, model, ASR, TTS or wake-word engine is bundled |
| `voice/integration` | Deterministic voice-to-core bridge | Re-enters the canonical core; no real executor or engine |
| `apps/*` | Local data models and policies | No Android components, content providers or storage I/O |
| `device/configuration` | Frozen device descriptor | Must be mapped to AOSP product makefiles inside a checkout |
| `kernel/configuration` | Config validation rules | Must be applied to real kernel fragments on Linux |
| `graphics`, `security`, `installer`, `recovery`, `tests` | Testable policy logic | No boot, disk, recovery or privileged operation is performed |

## Canonical boundary added in the current increment

The canonical runtime core is `daymate/core`. `daymate/core-kotlin` remains a preserved reference implementation under `com.daymate.reference.core` and is not used at runtime.

- A validation receipt is issued only by `ValidationReceiptAuthority` after canonical validation. The dispatcher consumes it exactly once and rejects forged, mismatched, expired and reused receipts. Adapters default to `DenyAllValidationReceiptAuthority`.
- A confirmation token is issued only by `ConfirmationAuthority` and is bound to one request, typed action, requester and receipt. Expiry, cancellation and one-time consumption are authority-owned. Adapters default to `DenyAllConfirmationAuthority`.
- `SafetyController` delegates all confirmation state to the authority; it no longer reconstructs a synthetic pending action from a token.
- `TypedActionHandler<T>` re-checks parameter kind before invoking a closed typed callback. No shell text, script path, process launcher, reflection hook or network client exists in the dispatch path.
- `CoreConfiguration` is strict and schema-versioned. Unknown keys, wrong types, duplicate values, malformed JSON and unsupported versions are rejected; `CoreConfigurationStore` keeps the last good snapshot.
- `NAVIGATE_SETTINGS` is low-risk navigation only. `SET_SYSTEM_SETTING` remains discovery-only and is rejected by policy.

## Required future integration points

### AOSP product and apps

Inside an authorized AOSP checkout only:

1. Create `device/daymate/x86_64/` product files derived from the Cuttlefish
   x86_64 product; do not copy permissive SELinux or `test-keys` settings.
2. Add DAYMATE Kotlin/Compose apps under `packages/apps/Daymate*`. Use Soong
   `Android.bp` only inside that source tree.
3. Map `ServiceSpec` values to real bound/foreground services with explicit
   permissions and lifecycle ownership.
4. Map `SystemUiBridge` to SystemUI contributions using stable public APIs
   wherever possible; framework changes require separate review.
5. Add default permissions, overlays and product packages only after the AOSP
   baseline boots successfully.

### Voice

- `AudioCaptureAdapter` / `AudioRenderAdapter` are the only microphone/speaker
  boundaries. They are interfaces, not implementations.
- `SpeechRecognitionAdapter`, `SpeechSynthesisAdapter` and `WakeWordDetector`
  require approved engines and licensed local models. None are downloaded or
  bundled in Phase 1.
- `ThresholdWakeWordGate`, `EnergyVoiceActivityDetector`, `LanguageDetector` and
  `RuleBasedIntentParser` are deterministic test doubles/architecture checks,
  not trained models. They must not be advertised as speech intelligence.
- Push-to-talk is the only Phase 1 activation path; local wake word is second
  and approval-gated.
- `VoicePipeline` produces a typed `PlannedAction` and the originating `Intent`;
  it never executes it. The core validator, safety controller and platform
  executors remain mandatory.
- `VoiceSafetyGate` is fail-closed: unsupported languages, low confidence,
  unsupported slot keys, shell/exec/pipe/substitution tokens, unsupported
  intents and settings mutation are rejected before planning reaches the core.
- `VoiceCoreBridge` maps only closed planner descriptors to canonical typed
  actions. It rejects malformed request IDs, unknown actions, disallowed
  packages and unsupported settings destinations. Voice cannot confirm its own
  consequential action; touch or system confirmation is required and consumed
  once.

### Kernel, boot, installer and recovery

- Kernel fragments must be validated with `KernelConfigPolicy` before being
  applied to the `android16-6.12` tree.
- UEFI/GRUB/initramfs, installer and recovery directories contain contracts and
  status documentation only. No image, partition table or boot asset is present.
- The Android 9 ISO at the workspace root is immutable reference material and
  must not be mounted, modified or used as a Phase 1 build base.

### Security and privacy

- Security options, SELinux policy, keystore, verified boot and signing keys
  must be implemented by the platform layer after explicit approval.
- `PrivacyBudget.PHASE_1` forbids audio retention and remote processing.
- Confirmation tokens are correlation identifiers only, not authentication.
- `SecretRedactor` is a defensive logging helper, not a secret manager.

## Verification boundary

Run:

```powershell
python "DAYMATE OS_code\build\verify_all.py"
```

The last run reported `system: PASS`, `architecture: PASS`,
`daymate_core: PASS`, `kotlin_core: PASS` and `rust_core: PASS`, with 96/0
architecture checks, 138/0 system checks, 39/0 canonical core checks, 31/0
reference core checks and 21/0 Rust self-test checks.

These commands compile/test only what exists locally. A passing result does not
claim AOSP build, device boot, model inference, Android security or hardware
operation. The authoritative final reports are in the workspace `documentation/`
directory.

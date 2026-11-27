# DAYMATE OS source file inventory

**Date:** 2026-11-27  
**Workspace:** `D:\prototype\DAYMATE OS\DAYMATE OS_code`  
**Rule:** generated directories (`target/`, `.gradle/`, `tools/.*build/`, `__pycache__/`, `references/build-your-own-x/`) are excluded.  
**Status:** `IMPLEMENTED`, `CONTRACT`, `DOCUMENTATION`, `TOOL`, `BLOCKED`.

This inventory records every non-generated source, tooling and documentation file currently present. It deliberately lists absent platform files separately so they are not mistaken for implemented work.

## 1. Kotlin sources — Phase 1 cores

| Path | Status | Purpose |
|---|---|---|
| `daymate/core/src/main/kotlin/com/daymate/core/Models.kt` | IMPLEMENTED | Typed action, result, confirmation and context models |
| `daymate/core/src/main/kotlin/com/daymate/core/ActionRegistry.kt` | IMPLEMENTED | Duplicate-rejecting typed action registry |
| `daymate/core/src/main/kotlin/com/daymate/core/ActionValidator.kt` | IMPLEMENTED | Validation issues, receipts and local policy |
| `daymate/core/src/main/kotlin/com/daymate/core/SafetyController.kt` | IMPLEMENTED | Confirmation lifecycle, expiry and dangerous-action rejection |
| `daymate/core/src/main/kotlin/com/daymate/core/ActionDispatcher.kt` | IMPLEMENTED | Receipt-gated typed handler dispatch and status tracking |
| `daymate/core/src/main/kotlin/com/daymate/core/ContextManager.kt` | IMPLEMENTED | Bounded session, language and pending-confirmation state |
| `daymate/core/src/main/kotlin/com/daymate/core/DaymateCore.kt` | IMPLEMENTED | Local facade joining registry, validation, safety and dispatch |
| `daymate/core/src/test/kotlin/com/daymate/core/tests/CoreTestRunner.kt` | TOOL | 31 offline behavioural checks |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/Action.kt` | IMPLEMENTED | Earlier closed typed action set |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/Capability.kt` | IMPLEMENTED | Earlier capability model |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/Confirmation.kt` | IMPLEMENTED | Earlier confirmation lifecycle |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/Dispatch.kt` | IMPLEMENTED | Earlier safe dispatch interface |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/Policy.kt` | IMPLEMENTED | Earlier allow-list policy |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/Validation.kt` | IMPLEMENTED | Earlier request validation |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/Audit.kt` | IMPLEMENTED | Payload-free audit events |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/ActionEngine.kt` | IMPLEMENTED | Earlier facade |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/Json.kt` | IMPLEMENTED | Strict dependency-free JSON parser |
| `daymate/core-kotlin/src/main/kotlin/com/daymate/core/PolicyConfig.kt` | IMPLEMENTED | Strict policy configuration loader |
| `daymate/core-kotlin/src/test/kotlin/com/daymate/core/tests/CoreTestRunner.kt` | TOOL | 31 offline behavioural checks |

## 2. Kotlin sources — platform-neutral architecture

| Path | Status | Purpose |
|---|---|---|
| `daymate/shell/src/main/kotlin/com/daymate/shell/AdaptiveShell.kt` | IMPLEMENTED | Surface layout validation and fallback selection |
| `daymate/systemui/src/main/kotlin/com/daymate/platform/systemui/SystemUiBridge.kt` | CONTRACT | Future SystemUI status/confirmation boundary; no Android API |
| `daymate/launcher/src/main/kotlin/com/daymate/launcher/LauncherModel.kt` | IMPLEMENTED | Bounded duplicate-free pinned launcher model |
| `daymate/settings/src/main/kotlin/com/daymate/settings/SettingsPreferences.kt` | IMPLEMENTED | Language, PTT, local-only and theme preferences |
| `daymate/services/src/main/kotlin/com/daymate/services/ServiceContract.kt` | CONTRACT | Service descriptor/registry for future Android mapping |
| `daymate/accessibility/src/main/kotlin/com/daymate/accessibility/AccessibilityPreferences.kt` | IMPLEMENTED | Accessibility preference state and change model |
| `daymate/design/src/main/kotlin/com/daymate/design/DesignTokens.kt` | IMPLEMENTED | Design constraints and contrast calculation |
| `voice/audio/src/main/kotlin/com/daymate/voice/audio/AudioModels.kt` | CONTRACT | PCM frame model, RMS metric, capture/render interfaces |
| `voice/wakeword/src/main/kotlin/com/daymate/voice/wakeword/WakeWordDetector.kt` | CONTRACT | Wake-word interface plus deterministic threshold test gate |
| `voice/vad/src/main/kotlin/com/daymate/voice/vad/VoiceActivityDetector.kt` | CONTRACT | VAD interface plus energy test detector |
| `voice/asr/src/main/kotlin/com/daymate/voice/asr/SpeechRecognitionAdapter.kt` | CONTRACT | ASR adapter registry and explicit unavailable result |
| `voice/tts/src/main/kotlin/com/daymate/voice/tts/SpeechSynthesisAdapter.kt` | CONTRACT | TTS adapter and explicit unavailable result |
| `voice/language/src/main/kotlin/com/daymate/voice/language/LanguageDetection.kt` | IMPLEMENTED | Deterministic English/Hindi script/token heuristic |
| `voice/context/src/main/kotlin/com/daymate/voice/context/VoiceContext.kt` | IMPLEMENTED | Bounded conversation turns |
| `voice/context/src/main/kotlin/com/daymate/voice/session/VoiceSessionController.kt` | IMPLEMENTED | Callback-free voice session state machine |
| `voice/nlu/src/main/kotlin/com/daymate/voice/nlu/Intent.kt` | IMPLEMENTED | Typed intents and deterministic rule parser |
| `voice/planner/src/main/kotlin/com/daymate/voice/planner/ActionPlanner.kt` | IMPLEMENTED | Intent to typed action descriptor; no execution |
| `voice/pipeline/src/main/kotlin/com/daymate/voice/pipeline/VoicePipeline.kt` | IMPLEMENTED | Turn wiring with injected ASR and explicit failure |
| `apps/assistant/src/main/kotlin/com/daymate/apps/assistant/AssistantAppModel.kt` | IMPLEMENTED | Bounded assistant conversation state |
| `apps/notes/src/main/kotlin/com/daymate/apps/notes/NoteStore.kt` | IMPLEMENTED | Local note validation/storage model |
| `apps/tasks/src/main/kotlin/com/daymate/apps/tasks/TaskStore.kt` | IMPLEMENTED | Task state transitions |
| `apps/files/src/main/kotlin/com/daymate/apps/files/FileScope.kt` | IMPLEMENTED | Declarative file scope/query; no filesystem I/O |
| `apps/browser/src/main/kotlin/com/daymate/apps/browser/BrowserPolicy.kt` | IMPLEMENTED | Offline-first URL decision policy; no network request |
| `device/configuration/src/main/kotlin/com/daymate/device/configuration/DeviceProfile.kt` | IMPLEMENTED | Frozen Android 16/x86_64 device descriptor |
| `kernel/configuration/src/main/kotlin/com/daymate/kernel/configuration/KernelConfigPolicy.kt` | IMPLEMENTED | Config fragment syntax and security-switch guardrails |
| `graphics/src/main/kotlin/com/daymate/graphics/AdaptiveLayoutPolicy.kt` | IMPLEMENTED | Window size classes and column policy |
| `security/src/main/kotlin/com/daymate/security/PrivacyPolicy.kt` | IMPLEMENTED | Phase 1 privacy budget, bounded audit log and redaction |
| `installer/src/main/kotlin/com/daymate/installer/InstallPlan.kt` | IMPLEMENTED | Declarative install plan; no destructive operation |
| `recovery/src/main/kotlin/com/daymate/recovery/RecoveryActionPolicy.kt` | IMPLEMENTED | Recovery confirmation/update policy; no recovery image |
| `tests/src/main/kotlin/com/daymate/architecture/tests/ArchitectureTestRunner.kt` | TOOL | 75 offline cross-subsystem checks |

## 2b. Kotlin sources — system and application foundations

| Path | Status | Purpose |
|---|---|---|
| `daymate/lockscreen/src/main/kotlin/com/daymate/lockscreen/LockScreenPolicy.kt` | IMPLEMENTED | Lock state machine; delegates auth to Android |
| `daymate/notifications/src/main/kotlin/com/daymate/notifications/NotificationCenter.kt` | IMPLEMENTED | Channel registration and bounded notification records |
| `daymate/quicksettings/src/main/kotlin/com/daymate/quicksettings/QuickSettingsModel.kt` | IMPLEMENTED | Tile toggles, values and unavailable hardware state |
| `voice/action_engine/src/main/kotlin/com/daymate/voice/actionengine/ActionEngine.kt` | CONTRACT | Receipt-gated typed action engine |
| `voice/safety/src/main/kotlin/com/daymate/voice/safety/VoiceSafetyGate.kt` | IMPLEMENTED | Confidence and confirmation decisions |
| `apps/settings/src/main/kotlin/com/daymate/apps/settings/SettingsNavigation.kt` | IMPLEMENTED | 20-section navigation and truthful availability |
| `apps/launcher/src/main/kotlin/com/daymate/apps/launcher/AppDrawer.kt` | IMPLEMENTED | Search, recents and keyboard navigation |
| `apps/app_store/src/main/kotlin/com/daymate/apps/appstore/AppStoreModel.kt` | IMPLEMENTED | Consent, architecture and licence-aware install policy |
| `apps/calculator/src/main/kotlin/com/daymate/apps/calculator/SafeCalculator.kt` | IMPLEMENTED | Restricted arithmetic evaluator |
| `apps/clock/src/main/kotlin/com/daymate/apps/clock/ClockModel.kt` | IMPLEMENTED | Time-zone validation, clock format and timers |
| `apps/calendar/src/main/kotlin/com/daymate/apps/calendar/CalendarModel.kt` | IMPLEMENTED | Calendar events and overlap queries |
| `apps/media/src/main/kotlin/com/daymate/apps/media/MediaController.kt` | IMPLEMENTED | Playback state and track navigation |
| `apps/accessibility_tools/src/main/kotlin/com/daymate/apps/accessibility/AccessibilityTools.kt` | IMPLEMENTED | Announcements, large text and Hindi/English errors |
| `device/product/src/main/kotlin/com/daymate/device/product/ProductManifest.kt` | IMPLEMENTED | Frozen product descriptor |
| `device/sepolicy/src/main/kotlin/com/daymate/device/sepolicy/PolicyRuleModel.kt` | CONTRACT | Rule validation and permissive-state rejection |
| `boot/kernel_boot/src/main/kotlin/com/daymate/boot/kernelboot/KernelCommandLine.kt` | IMPLEMENTED | Kernel command-line guardrails |
| `boot/boot_configuration/src/main/kotlin/com/daymate/boot/bootconfiguration/BootConfiguration.kt` | IMPLEMENTED | Boot entry model |
| `installer/partitioning/src/main/kotlin/com/daymate/installer/partitioning/PartitionLayout.kt` | IMPLEMENTED | Partition bounds and overlap validation |
| `installer/installation/src/main/kotlin/com/daymate/installer/installation/InstallStateMachine.kt` | IMPLEMENTED | Installer lifecycle state machine |
| `installer/filesystem/src/main/kotlin/com/daymate/installer/filesystem/FilesystemPolicy.kt` | IMPLEMENTED | Mount and format guardrails |
| `installer/boot_configuration/src/main/kotlin/com/daymate/installer/bootconfiguration/InstalledBootConfig.kt` | IMPLEMENTED | Installed boot entry builder |
| `installer/recovery_integration/src/main/kotlin/com/daymate/installer/recoveryintegration/RecoveryHandoff.kt` | IMPLEMENTED | Recovery handoff policy |
| `graphics/display/src/main/kotlin/com/daymate/graphics/display/DisplayPolicy.kt` | IMPLEMENTED | Display mode validation and scaling |
| `graphics/rendering/src/main/kotlin/com/daymate/graphics/rendering/FrameBudget.kt` | IMPLEMENTED | Frame budget guardrail |
| `graphics/compositor/src/main/kotlin/com/daymate/graphics/compositor/LayerStack.kt` | IMPLEMENTED | Layer ordering/visibility model |
| `graphics/themes/src/main/kotlin/com/daymate/graphics/themes/ThemePalette.kt` | IMPLEMENTED | Contrast-checked palettes |
| `graphics/adaptive_ui/src/main/kotlin/com/daymate/graphics/adaptiveui/AdaptiveUiPolicy.kt` | IMPLEMENTED | Pane count and keyboard shortcut policy |
| `security/permissions/src/main/kotlin/com/daymate/security/permissions/PermissionEvaluator.kt` | IMPLEMENTED | Permission decision model |
| `security/selinux/src/main/kotlin/com/daymate/security/selinux/SeLinuxGuard.kt` | IMPLEMENTED | Enforcing-state guardrail |
| `security/privacy/src/main/kotlin/com/daymate/security/privacy/DataRetentionPolicy.kt` | IMPLEMENTED | Local retention policies |
| `security/app_security/src/main/kotlin/com/daymate/security/appsecurity/PackageVerification.kt` | IMPLEMENTED | Signature-based package trust |
| `security/boot_security/src/main/kotlin/com/daymate/security/bootsecurity/VerifiedBootPolicy.kt` | IMPLEMENTED | Verified-boot release acceptance |
| `build/configuration/src/main/kotlin/com/daymate/build/configuration/BuildConfiguration.kt` | IMPLEMENTED | Frozen lunch target validation |
| `build/validation/src/main/kotlin/com/daymate/build/validation/ReleaseGateEvaluator.kt` | IMPLEMENTED | Ten release gates and evidence status |
| `build/packaging/src/main/kotlin/com/daymate/build/packaging/ReleaseManifest.kt` | IMPLEMENTED | Release artifact manifest |
| `build/iso/src/main/kotlin/com/daymate/build/iso/IsoBuildPlan.kt` | IMPLEMENTED | ISO input validation; rejects renamed system images |
| `tests/system/src/main/kotlin/com/daymate/architecture/tests/SystemTestRunner.kt` | TOOL | 93 offline system checks |

## 2c. Test-category boundary documents

`tests/unit/README.md`, `tests/integration/README.md`, `tests/system/README.md`, `tests/boot/README.md`, `tests/compatibility/README.md`, `tests/security/README.md`, `tests/accessibility/README.md` and `tests/performance/README.md` are `DOCUMENTATION` files defining executable scope, commands and unverified platform boundaries. They are not test stubs.

## 3. Rust sources

| Path | Status | Purpose |
|---|---|---|
| `daymate/core/Cargo.toml` | IMPLEMENTED | Dependency-free crate manifest |
| `daymate/core/Cargo.lock` | IMPLEMENTED | Locked crate graph |
| `daymate/core/src/lib.rs` | IMPLEMENTED | Rust library entry point |
| `daymate/core/src/action.rs` | IMPLEMENTED | Rust typed actions |
| `daymate/core/src/error.rs` | IMPLEMENTED | Rust error model |
| `daymate/core/src/policy.rs` | IMPLEMENTED | Rust allow-list policy |
| `daymate/core/src/config.rs` | IMPLEMENTED | Rust strict JSON configuration |
| `daymate/core/src/audit.rs` | IMPLEMENTED | Rust payload-free audit events |
| `daymate/core/src/service.rs` | IMPLEMENTED | Rust service/executor boundary |
| `daymate/core/src/bin/selftest.rs` | TOOL | Offline Rust self-test binary |
| `daymate/core/tests/policy_integration.rs` | TOOL | Rust policy integration test source |
| `tools/windows_selftest_startup.rs` | TOOL | Windows self-test linker startup shim |

## 4. Build and verification tooling

| Path | Status | Purpose |
|---|---|---|
| `tools/verify_core.py` | TOOL | Rust fmt, rustfmt, Clippy, build and self-test verifier |
| `tools/verify_daymate_core.py` | TOOL | Kotlin Phase 1 core cached-compiler verifier |
| `tools/verify_kotlin_core.py` | TOOL | Earlier Kotlin core cached-compiler verifier |
| `tools/verify_architecture.py` | TOOL | Cross-subsystem Kotlin compile/test verifier |
| `tools/verify_system.py` | TOOL | Compiles 67 Kotlin sources; runs architecture and system test runners |
| `build/scripts/host_readiness.py` | TOOL | Read-only AOSP build-host readiness JSON report |
| `tools/windows_selftest.py` | TOOL | Windows offline Rust self-test link/run helper |
| `build/verify_all.py` | TOOL | Aggregates all four verifiers |
| `daymate/core/build.gradle.kts` | TOOL | Standard Gradle config for `daymate/core` (offline plugin blocked on this host) |
| `daymate/core/settings.gradle.kts` | TOOL | Gradle settings for `daymate/core` |
| `daymate/core-kotlin/build.gradle.kts` | TOOL | Standard Gradle config for earlier core |
| `daymate/core-kotlin/settings.gradle.kts` | TOOL | Gradle settings for earlier core |

## 5. Documentation and integration contracts

| Path | Status | Purpose |
|---|---|---|
| `README.md` | DOCUMENTATION | Workspace index and verification entry points |
| `README.before-core-kotlin-phase1.md` | DOCUMENTATION | Preserved pre-Kotlin workspace README |
| `daymate/README.md` | DOCUMENTATION | Platform-neutral DAYMATE subsystem index |
| `voice/README.md` | DOCUMENTATION | Voice architecture and approval boundaries |
| `voice/session/README.md` | DOCUMENTATION | Session state location and push-to-talk boundary |
| `voice/models/README.md` | DOCUMENTATION | No-model-by-policy boundary |
| `apps/README.md` | DOCUMENTATION | Application model index |
| `aosp/README.md` | DOCUMENTATION | Frozen AOSP baseline and no-checkout boundary |
| `boot/README.md` | DOCUMENTATION | Boot boundary; no boot assets |
| `boot/uefi/README.md` | DOCUMENTATION | UEFI integration contract |
| `boot/bootloader/README.md` | DOCUMENTATION | Bootloader integration contract |
| `boot/initramfs/README.md` | DOCUMENTATION | Initramfs integration contract |
| `build/README.md` | DOCUMENTATION | Aggregate verification instructions |
| `device/daymate_x86_64/README.md` | DOCUMENTATION | Future product boundary; no product makefile |
| `device/configuration/README.md` | DOCUMENTATION | Frozen device profile documentation |
| `device/permissions/README.md` | DOCUMENTATION | Permission/SELinux boundary |
| `device/init/README.md` | DOCUMENTATION | Init integration boundary |
| `device/overlays/README.md` | DOCUMENTATION | Overlay boundary |
| `graphics/README.md` | DOCUMENTATION | Adaptive layout boundary |
| `installer/README.md` | DOCUMENTATION | Installer safety boundary |
| `kernel/README.md` | DOCUMENTATION | Kernel source boundary |
| `kernel/configuration/` | IMPLEMENTED | Kotlin config policy plus source directory |
| `kernel/patches/README.md` | DOCUMENTATION | No-patches-by-policy boundary |
| `kernel/documentation/README.md` | DOCUMENTATION | Authoritative kernel references |
| `recovery/README.md` | DOCUMENTATION | Recovery boundary |
| `security/README.md` | DOCUMENTATION | Security/privacy boundary |
| `tests/README.md` | DOCUMENTATION | Architecture test scope |
| `documentation/BUILD_AND_TEST_REPORT.md` | DOCUMENTATION | Exact commands, results and blockers |
| `documentation/CODING_CONVENTIONS.md` | DOCUMENTATION | Code conventions |
| `documentation/DEVELOPMENT_PROGRESS_TRACKER.md` | DOCUMENTATION | Progress tracker |
| `documentation/IMPLEMENTATION_LOG.md` | DOCUMENTATION | Chronological implementation evidence |
| `documentation/IMPLEMENTATION_STATUS.md` | DOCUMENTATION | Component status tracker |
| `documentation/FINAL_PROJECT_AUDIT.md` | DOCUMENTATION | Full audit, host gate and release gates |
| `documentation/DEPENDENCY_AND_LICENSE_REPORT.md` | DOCUMENTATION | External component and licence register |
| `documentation/HARDWARE_COMPATIBILITY.md` | DOCUMENTATION | Host and target hardware status |
| `documentation/SECURITY_REPORT.md` | DOCUMENTATION | Implemented guardrails and unverified platform security |
| `documentation/ISO_BUILD_GUIDE.md` | DOCUMENTATION | Reproducible ISO procedure; not executed |
| `documentation/KNOWN_ISSUES.md` | DOCUMENTATION | Blockers, limitations and resolved defects |
| `documentation/INTEGRATION_BOUNDARIES.md` | DOCUMENTATION | Implemented vs future AOSP/hardware/engine boundary |
| `documentation/PHASE_1_IMPLEMENTATION_STATUS.md` | DOCUMENTATION | Phase 1-specific status |
| `documentation/REFERENCE_IMPLEMENTATION_MAP.md` | DOCUMENTATION | Official and secondary reference map |
| `documentation/SOURCE_FILE_INVENTORY.md` | DOCUMENTATION | This file |
| `documentation/SOURCE_INVENTORY_AND_OWNERSHIP.md` | DOCUMENTATION | Earlier ownership inventory |
| `daymate/core/README.md` | DOCUMENTATION | Rust + Kotlin core documentation |
| `daymate/core/README.rust-backup.md` | DOCUMENTATION | Preserved original Rust README |
| `daymate/core-kotlin/README.md` | DOCUMENTATION | Earlier Kotlin module documentation |

## 6. Intentionally absent platform files

These are **not present** and are not claimed as implemented:

- `aosp/` Android 16 source tree, manifests, framework patches and `Android.bp`;
- AIDL interfaces, Binder services, Android `Service`/`Activity`/`View` classes;
- `device/daymate_x86_64/AndroidProducts.mk`, product makefiles, `init.rc`, SELinux policy and resource overlays;
- kernel source, defconfig fragments, patches and build artifacts;
- UEFI, GRUB, bootloader, initramfs, boot image and ISO assets;
- installer/recovery images and partition-writing code;
- voice models, engines, wake-word weights, recorded audio and benchmark results;
- signing keys, certificates, keystores, credentials and tokens;
- VM changes, Cuttlefish runs and full AOSP builds.

## 7. Verification summary

| Command | Result |
|---|---|
| `python "DAYMATE OS_code\build\verify_all.py"` | All five verifiers PASS |
| `python "DAYMATE OS_code\tools\verify_system.py"` | 67 sources compile; 75 + 93 checks, 0 failures |
| `python "DAYMATE OS_code\tools\verify_architecture.py"` | 30 sources compile; 75 checks, 0 failures |
| `python "DAYMATE OS_code\tools\verify_daymate_core.py"` | 8 sources compile; 31 checks, 0 failures |
| `python "DAYMATE OS_code\tools\verify_kotlin_core.py"` | 11 sources compile; 31 checks, 0 failures |
| `python "DAYMATE OS_code\tools\verify_core.py"` | fmt, rustfmt, Clippy, build, 14 checks, 0 failures |

A passing local verifier never implies AOSP build, device boot, model inference, audio capture, disk write or network operation.

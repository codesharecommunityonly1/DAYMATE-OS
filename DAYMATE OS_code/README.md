# DAYMATE OS code workspace

This directory is the permanent home for DAYMATE OS implementation work.

> **Current state:** the required Phase 1 Kotlin Core is implemented at `daymate/core/` alongside the original Rust crate (31 + 14 checks passing). Platform-neutral foundations now cover the full planned source architecture: desktop shell components, voice pipeline and safety, essential application models, device/product/security policy, boot/installer/recovery state, graphics policies and build/release validation. `tools/verify_system.py` compiles 67 Kotlin sources and reports `75 + 93 checks, 0 failures`. No AOSP source, kernel source, voice model, Android service, operating-system build or ISO has been created or downloaded here.

All source code, implementation files, scripts, build configurations and code-related assets must be created inside this directory, not scattered across the project root.

## Folder purposes

| Folder | Current state |
|---|---|
| `aosp/` | No AOSP tree; `README.md` records the frozen Android 16 baseline boundary |
| `apps/` | Assistant, notes, tasks, files, browser, settings, launcher, app store, calculator, clock, calendar, media and accessibility-tool models |
| `boot/` | UEFI/bootloader/initramfs boundaries plus kernel command-line and boot-entry models; no boot assets |
| `build/` | Build configuration, release gates, ISO planning, host readiness script and aggregate verifier |
| `device/` | Frozen profile, product manifest, permissions, init, overlays and SELinux rule model |
| `graphics/` | Display, rendering, compositor, themes and adaptive UI policies |
| `daymate/` | `core` (Rust + Kotlin Phase 1), earlier `core-kotlin`, shell, SystemUI, launcher, settings, services, accessibility, design, lock screen, notifications and quick settings |
| `installer/` | Partitioning, install state machine, filesystem policy, boot config and recovery handoff models; no destructive operations |
| `kernel/` | Config validation policy and integration documentation; no kernel source |
| `recovery/` | Recovery action policy; no recovery image |
| `security/` | Permissions, SELinux, privacy, package security, boot security and audit policies |
| `tests/` | Architecture/system test runners plus category-specific boundary documents |
| `references/` | Authorized shallow Build Your Own X reference clone; ignored by Git |
| `tools/` | Architecture, system, Rust and Kotlin offline verification tooling |
| `vendor/` | Empty; reserved for license-reviewed vendor assets |
| `voice/` | Audio, wake word, VAD, ASR, TTS, language, context, NLU, planner, pipeline, session and model boundaries |
| `documentation/` | Status, inventory, conventions, integration boundaries and tracker documents |

Architecture, research, decisions and planning documentation remain in the project-level `documentation/` directory. Project-level Git files such as `.gitignore` and the root `README.md` remain at the project root.

## Implemented layers

### `daymate/core`

A dependency-free Rust library and self-test binary plus the required Kotlin/JVM Phase 1 module in the same directory. It defines the auditable typed-action decision layer: registry, validation receipts, safety controller, dispatcher, context manager and local facade. It does not start services, bind Android APIs or execute arbitrary commands.

### `daymate/core-kotlin`

The preserved earlier Kotlin module: typed actions, allow-list policy, capability checks, confirmation/cancellation state, timeout handling, safe dispatch interfaces and payload-free audit events.

### Cross-subsystem foundations

- `daymate/shell`, `launcher`, `systemui`, `settings`, `services`, `accessibility`, `design`: testable models and integration contracts.
- `voice/*`: replaceable adapter interfaces, session state, deterministic heuristics and explicit unavailable-engine behaviour. No microphone, ASR/TTS engine, wake-word model or audio data is bundled.
- `apps/*`, `device/configuration`, `kernel/configuration`, `graphics`, `security`, `installer`, `recovery`: local policies and models that a future platform layer must map to real Android/AOSP components.

See `documentation/INTEGRATION_BOUNDARIES.md` for the exact line between implemented code and future AOSP/hardware/engine integration.

## Verification

From the project root:

```powershell
python "DAYMATE OS_code\build\verify_all.py"
```

Or run individual verifiers:

```powershell
python "DAYMATE OS_code\tools\verify_system.py"
python "DAYMATE OS_code\tools\verify_architecture.py"
python "DAYMATE OS_code\tools\verify_core.py"
python "DAYMATE OS_code\tools\verify_kotlin_core.py"
python "DAYMATE OS_code\tools\verify_daymate_core.py"
```

Latest aggregate result: all five verifiers passed (`system 75 + 93`, `architecture 75`, `daymate core Kotlin 31`, `earlier Kotlin 31`, `Rust 14`; zero failures). `build/scripts/host_readiness.py` reports `DO_NOT_START_FULL_AOSP_BUILD` on this host.

The Rust script runs formatting checks, Clippy with warnings denied, an offline library build and a project-local single-threaded self-test because standard libtest linking is unavailable on this Windows host. The Kotlin scripts compile sources using an already-cached Kotlin 1.9.23 compiler. Gradle execution is blocked on this host by offline plugin-metadata gaps; this is recorded as `BLOCKED`, not as a pass. No script downloads dependencies.

Exact results are recorded in `documentation/BUILD_AND_TEST_REPORT.md`, `documentation/PHASE_1_IMPLEMENTATION_STATUS.md` and `documentation/IMPLEMENTATION_STATUS.md`.

## Code documentation

- `documentation/FINAL_PROJECT_AUDIT.md`
- `documentation/INTEGRATION_BOUNDARIES.md`
- `documentation/SOURCE_FILE_INVENTORY.md`
- `documentation/DEPENDENCY_AND_LICENSE_REPORT.md`
- `documentation/HARDWARE_COMPATIBILITY.md`
- `documentation/SECURITY_REPORT.md`
- `documentation/ISO_BUILD_GUIDE.md`
- `documentation/KNOWN_ISSUES.md`
- `documentation/PHASE_1_IMPLEMENTATION_STATUS.md`
- `documentation/REFERENCE_IMPLEMENTATION_MAP.md`
- `documentation/IMPLEMENTATION_STATUS.md`
- `documentation/IMPLEMENTATION_LOG.md`
- `documentation/BUILD_AND_TEST_REPORT.md`
- `documentation/SOURCE_INVENTORY_AND_OWNERSHIP.md`
- `documentation/CODING_CONVENTIONS.md`
- `documentation/DEVELOPMENT_PROGRESS_TRACKER.md`

## Generated artifacts

Cargo `target/` directories, `tools/.daymate_build/`, `tools/.daymate_kotlin_build/`, `tools/.kotlin_build/` and `tools/.daymate_architecture_build/` are generated locally and ignored by Git. The Windows self-test artifacts and Kotlin compiler output are development tooling only and are not product code.

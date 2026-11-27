# DAYMATE OS code workspace

This directory is the permanent home for DAYMATE OS implementation work.

> **Current state:** two independent implementation increments are complete. The Rust `daymate-core` crate provides typed action contracts, allow-list policy evaluation, strict JSON configuration loading and privacy-preserving audit events. The Kotlin `daymate-core-kotlin` module adds typed commands, capability checks, confirmation/cancellation state, safe dispatch and payload-free audit. Both have offline verification. An authorized shallow reference clone of Build Your Own X exists under `references/`. No AOSP source, kernel source, voice model, Android service, operating system build or ISO has been created or downloaded here.

All source code, implementation files, scripts, build configurations and code-related assets must be created inside this directory, not scattered across the project root.

## Folder purposes

| Folder | Current state |
|---|---|
| `aosp/` | Empty; reserved for approved AOSP source checkout or source-related work |
| `apps/` | Empty; reserved for future DAYMATE system applications |
| `boot/` | Empty; reserved for boot-related configuration |
| `build/` | Empty; reserved for build scripts and build configuration |
| `device/` | Empty; reserved for DAYMATE device and product configuration |
| `graphics/` | Empty; reserved for graphics-related components |
| `daymate/` | Contains the Rust `core` crate and Kotlin `core-kotlin` module |
| `installer/` | Empty; reserved for installer-related work |
| `kernel/` | Empty; reserved for kernel configuration and fragments |
| `recovery/` | Empty; reserved for recovery-related work |
| `security/` | Empty; reserved for security integration work |
| `tests/` | Empty; crate-local tests live under `daymate/core/tests` for now |
| `references/` | Contains the authorized shallow Build Your Own X reference clone; ignored by Git |
| `tools/` | Contains Rust/Kotlin offline verification and Windows self-test tooling |
| `vendor/` | Empty; reserved for license-reviewed vendor assets |
| `voice/` | Empty; reserved for voice adapters, fixtures and evaluation code |
| `documentation/` | Contains code-status, source-inventory, conventions and tracker documents |

Architecture, research, decisions and planning documentation remain in the project-level `documentation/` directory. Project-level Git files such as `.gitignore` and the root `README.md` remain at the project root.

## Implemented crate

### `daymate/core`

A dependency-free Rust library and self-test binary. It is not an Android app, launcher or OS build. It defines the auditable decision layer that a future platform-integrated service will call.

Key properties:

- closed set of typed actions; no arbitrary shell commands;
- allow-list policy with requester restrictions and confirmation requirements;
- strict dependency-free JSON configuration parser;
- audit events that never contain command text, note content or confirmation identifiers;
- no credentials, network access or external dependencies.

## Implemented Kotlin module

### `daymate/core-kotlin`

A standalone JVM library and test runner with typed actions, allow-list policy, capability checks, confirmation/cancellation state, timeout handling, safe dispatch interfaces and payload-free audit events. It is not an Android service or UI.

Key properties:

- closed typed action set; no arbitrary command or shell execution;
- validation rejects malformed packages, empty payloads, unsupported languages and out-of-range values;
- risky accessibility changes require explicit confirmation;
- cancellation, rejection and expiry are first-class outcomes;
- audit records contain action type identifiers and decisions only.

## Verification

From the project root:

```powershell
python "DAYMATE OS_code\tools\verify_core.py"
python "DAYMATE OS_code\tools\verify_kotlin_core.py"
```

The Rust script runs formatting checks, Clippy with warnings denied, and the crate test path. On this Windows host, libtest cannot be linked because MSVC runtime import libraries are absent, so the script uses `tools/windows_selftest.py` to build and run the project-local single-threaded self-test with Rust's bundled linker.

The Kotlin script compiles all module sources using an already-cached Kotlin 1.9.23 compiler and runs 31 behavioural checks, including strict JSON policy configuration cases. Gradle execution is blocked on this host by offline plugin-metadata gaps; this is recorded as `BLOCKED`, not as a pass. No dependency is downloaded or installed by either script.

Exact results are recorded in `documentation/PHASE_1_IMPLEMENTATION_STATUS.md` and `documentation/IMPLEMENTATION_STATUS.md`.

## Code documentation

- `documentation/PHASE_1_IMPLEMENTATION_STATUS.md`
- `documentation/REFERENCE_IMPLEMENTATION_MAP.md`
- `documentation/IMPLEMENTATION_STATUS.md`
- `documentation/IMPLEMENTATION_LOG.md`
- `documentation/SOURCE_INVENTORY_AND_OWNERSHIP.md`
- `documentation/CODING_CONVENTIONS.md`
- `documentation/DEVELOPMENT_PROGRESS_TRACKER.md`

## Generated artifacts

Cargo `target/` directories, `tools/.daymate_build/` and `tools/.kotlin_build/` are generated locally and ignored by Git. The Windows self-test artifacts and Kotlin compiler output are development tooling only and are not product code.

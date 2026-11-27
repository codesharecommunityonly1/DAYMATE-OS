# Source inventory and module ownership

**Date:** 2026-11-27  
**Scope:** files currently present in `DAYMATE OS_code`.

## Tracked source and configuration

| Path | Owner | Responsibility |
|---|---|---|
| `README.md` | code workspace | Folder purposes, verification entry point, current implementation state |
| `daymate/core/Cargo.toml` | `daymate-core` | Crate manifest, dependency-free package definition, self-test binary target |
| `daymate/core/Cargo.lock` | `daymate-core` | Locked local dependency state; currently has no external packages |
| `daymate/core/README.md` | `daymate-core` | Module responsibilities, safety properties, integration boundary |
| `daymate/core/src/lib.rs` | `daymate-core` | Public module and type exports |
| `daymate/core/src/error.rs` | `daymate-core` | Typed errors and result alias |
| `daymate/core/src/action.rs` | `daymate-core` | Typed actions, validation, risk and requester contracts |
| `daymate/core/src/policy.rs` | `daymate-core` | Allow-list rules, decisions and policy engine |
| `daymate/core/src/config.rs` | `daymate-core` | Strict dependency-free JSON parser and policy configuration loader |
| `daymate/core/src/audit.rs` | `daymate-core` | Privacy-preserving audit events |
| `daymate/core/src/service.rs` | `daymate-core` | Evaluate-and-audit facade |
| `daymate/core/src/bin/selftest.rs` | `daymate-core` | Single-threaded behavioural self-test |
| `daymate/core/tests/policy_integration.rs` | `daymate-core` | Libtest integration checks for evaluation, confirmation and privacy |
| `tools/verify_core.py` | developer tooling | Offline verification orchestration |
| `tools/windows_selftest.py` | developer tooling | Windows linker fallback and self-test runner |
| `tools/windows_selftest_startup.rs` | developer tooling | Minimal Windows startup/TLS/allocator shim |
| `documentation/PHASE_1_IMPLEMENTATION_STATUS.md` | code documentation | Current implementation and exact verification results |
| `documentation/SOURCE_INVENTORY_AND_OWNERSHIP.md` | code documentation | This inventory |
| `documentation/CODING_CONVENTIONS.md` | code documentation | Rules for future code additions |
| `documentation/DEVELOPMENT_PROGRESS_TRACKER.md` | code documentation | Milestone status and next step |

## Current architecture coverage

Platform-neutral foundations now exist under `apps/`, `build/`, `daymate/{shell,systemui,launcher,settings,services,accessibility,design}/`, `device/configuration/`, `graphics/`, `installer/`, `kernel/configuration/`, `recovery/`, `security/`, `tests/`, `tools/` and all planned `voice/` subdirectories.

`aosp/`, `vendor/` and the boot/kernel/installer/recovery platform-integration subdirectories contain boundary documentation only. Their real source files remain intentionally absent until an authorized AOSP checkout, hardware target or boot path is available.

For the complete current file list and status, see `SOURCE_FILE_INVENTORY.md`. Ownership conventions in this document remain in force: core business rules must not depend on Android APIs, and adapters belong in separate future modules.

## Generated artifacts

The following are generated locally and excluded from Git:

- every crate `target/` directory;
- `tools/.daymate_build/`, `tools/.kotlin_build/`, `tools/.daymate_kotlin_build/` and `tools/.daymate_architecture_build/`, containing generated linker inputs and compiled classes.

Generated import libraries are derived from the local operating system's DLL export tables solely to link the self-test. They are not shipped, installed or used as product code.

## Ownership rules

- Platform-independent business rules belong in `daymate/core`.
- Android, Binder, permission and execution adapters must be added later under a separate module; core must not depend on them.
- Development scripts belong in `tools` and must not be placed at the project root.
- Architecture, research, decisions and plans remain in the project-level `documentation/` directory.
- Code-specific status and conventions remain in `DAYMATE OS_code/documentation/`.

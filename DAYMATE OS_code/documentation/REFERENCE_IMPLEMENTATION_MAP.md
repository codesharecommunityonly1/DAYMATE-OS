# Reference-to-implementation map

**Date:** 2026-11-27  
**Authority:** Official Android Open Source Project documentation is the primary technical authority. Build Your Own X is a secondary learning source only.  
**Frozen baseline:** Android 16, API 36, `android-16.0.0_r4`, `refs/tags/android-16.0.0_r4`, `BP4A.251205.006`, SPL `2025-12-05`, kernel family `android16-6.12`.

Only sources actually opened and inspected during this work are listed. No AOSP source checkout exists locally, so no claim is made about tag-specific source verification.

## Inspected sources

| ID | Source | Title / section actually inspected | What was verified |
|---|---|---|---|
| A1 | https://source.android.com/docs/setup/start | “Set up for Android development” | Repo wraps Git, manifests aggregate projects, hardware/software prerequisites apply, current page defaults to `android-latest-release`. |
| A2 | https://source.android.com/docs/setup/start/requirements | Requirements page | Current public guidance targets `android17-release` and states large disk/RAM requirements. This was recorded as a docs-version difference, not adopted. |
| A3 | https://source.android.com/docs/setup/download | “Download the Android source” | `repo init`/`repo sync` flow and manifest revision concept. No sync was performed. |
| A4 | https://source.android.com/docs/core/architecture | Android platform architecture | Layered architecture, AOSP vs Android compatibility, CDD/CTS/VTS distinction. |
| A5 | https://source.android.com/docs/core/architecture/aidl/aidl-hals | AIDL HALs | Stable AIDL is required for framework/vendor partition boundaries; HIDL remains where upstream uses it. |
| A6 | https://source.android.com/docs/security/overview | Android security overview | Multilayer security model, app sandbox, permissions, secure IPC and update posture. |
| A7 | https://source.android.com/docs/core/tests | Testing overview | Unit/instrumentation/CTS/VTS terminology and compatibility role. |
| B1 | `references/build-your-own-x/README.md` at commit `94e4be4102452119008fe47199f3cb915abe0c50` | Sections: 3D Renderer, Command-Line Tool, Emulator/Virtual Machine, Operating System, Shell; Origins & License | Repository is a tutorial index, not Android source. Listed bootloader, OS, shell, emulator and renderer tutorials. License: CC0. |
| B2 | https://os.phil-opp.com/ | “Writing an OS in Rust” index | Freestanding Rust binary, minimal x86_64 kernel, VGA text, testing, interrupts, paging, heap allocation and async concepts. |
| B3 | https://brennan.io/2015/01/16/write-a-shell-in-c/ | “Tutorial - Write a Shell in C” | Shell lifecycle: initialize, read, parse, execute, terminate; builtins vs child processes; no quoting/redirection in the toy shell. Blog licensed CC BY-SA 4.0. |

Tiny x86 Bootloader was listed in B1 but its external page could not be retrieved during this session. It is therefore **not** used as a basis for any implementation.

## Learning-to-implementation map

| DAYMATE component | Reference source | Useful concept | Actual implementation |
|---|---|---|---|
| Frozen Android baseline | A1, A2, A3 | Manifest revision selects a release; current docs may default to a different release | Baseline frozen in approved decisions. No source sync or build performed. |
| Platform-independent core contracts | A4, A6 | Keep untrusted input at a typed boundary; permissions/security are platform concerns | `daymate/core-kotlin` implements typed actions, validation, capabilities, confirmation, cancellation and payload-free audit. |
| Allow-list policy | A6 | Least privilege and explicit permission boundaries | `DaymatePolicy`, `ActionValidator` and `CapabilityStatus` in the Kotlin module. No arbitrary command execution. |
| Testing methodology | A7, B2 | Independent isolated tests before platform integration | `tools/verify_kotlin_core.py` compiles 11 Kotlin sources and runs 31 behavioural checks offline, including strict configuration parsing; Rust core separately runs 14 checks. |
| AOSP build integration | A1, A3 | Soong/Android.bp and repo-based source tree; Cuttlefish is a virtual target | NOT STARTED. Requires approved Linux host, AOSP checkout and platform integration approval. |
| Stable HAL interfaces | A5 | Stable AIDL across framework/vendor partition | NOT STARTED. No fake HAL or unsupported interface was created. |
| PC boot | B1 OS section, B2 | Boot process, paging, interrupts, freestanding kernels | RESEARCH ONLY. DAYMATE must use the Android 16 Linux kernel and AOSP boot flow; tutorial kernels are incompatible and are not copied. |
| Desktop shell | A4, B1 Shell section, B3 | Read/parse/execute lifecycle and shell architecture | RESEARCH ONLY. No DAYMATE shell is implemented; D3 restricts shell work in Phase 1. |
| Graphics | B1 3D Renderer section | Rendering fundamentals | RESEARCH ONLY. No renderer or shader code copied; Android graphics stack remains the authority. |
| Emulator / virtual machine | B1 Emulator section | Instruction interpretation and VM concepts | RESEARCH ONLY. Cuttlefish is an approved future validation target, not a DAYMATE emulator implementation. |
| Command-line tooling | B1 Command-Line Tool section | Small testable tools | `tools/verify_kotlin_core.py` and `tools/verify_core.py` are original Python automation, not copied tutorial code. |
| Voice actions | A4, A6 | Service communication and security boundaries | Only typed action contracts exist. No voice service, model, ASR or TTS implementation. |

## Applicability and incompatibilities

- **Applicable:** small, independently testable components; typed state machines; explicit validation; test-first boundaries; awareness of boot, memory and scheduling concepts.
- **Not applicable:** replacing the Android Linux kernel with a tutorial kernel; using a toy bootloader for Android 16; treating a C shell as an Android SystemUI; combining BIOS bootloader tutorials with AOSP's x86_64 boot requirements; copying tutorial code into DAYMATE modules.
- **License handling:** B1 is CC0; B3 is CC BY-SA 4.0. No code from either was copied. The BYOX clone is an ignored reference checkout, not vendored product code. Individual linked tutorials keep their own licenses and must be reviewed before any direct reuse.

## Version-specific limitation

The official pages inspected are current public documentation, not a locally verified copy of the `android-16.0.0_r4` tree. They show newer defaults such as `android-latest-release` and `android17-release`. DAYMATE does **not** follow those defaults. Tag-specific Android.bp, AIDL, permission and SystemUI APIs must be verified against an approved Android 16 checkout before platform implementation.

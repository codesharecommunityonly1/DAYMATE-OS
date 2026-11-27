# 04 — Recommended Architecture and Development Roadmap

**Status:** Proposal only. No OS development, major downloads, builds, or VM changes have started.  
**Date:** 2026-11-27

## 1. Viability summary

The existing `android-x86_64-9.0-r2.iso` is a genuine Android-x86 9.0-r2 x86_64 image with Linux 4.19.110, hybrid BIOS/UEFI boot, AOSP 9 components, and public source availability via Android-x86 `pie-x86`.

It is viable for:

- reference testing;
- app-level prototyping;
- launcher/voice/accessibility proof of concept;
- validating VirtualBox behavior.

It is not viable as a secure final production base because:

- Android 9 is end-of-life;
- security patch level is 2018-08-05;
- build is `userdebug` with `test-keys`;
- ADB is enabled by default;
- GMS is old (`9.0_r1`);
- Treble is disabled.

## 2. Recommended Android base

### Prototype base — now

Use the existing ISO unchanged:

```text
Android-x86 9.0-r2, x86_64, API 28
```

This allows work to begin without new downloads or ISO changes.

### Product base — after approval

Prefer a newer maintained Android-x86/AOSP x86 base, such as Android-x86 `r-x86` (Android 11) or another current maintained x86 Android source. Target:

```text
android_x86_64-userdebug   (development)
android_x86_64-user/release with project-owned signing keys (final)
```

If you choose to remain on Android 9, that should be an explicit documented exception because of security and compatibility risk.

## 3. Recommended architecture

### Platform and product layers

```text
AOSP / Android-x86 base
  ├─ Linux kernel, x86 HALs, SurfaceFlinger, Zygote
  ├─ Android framework, Settings, SystemUI, Accessibility APIs
  └─ DAYMATE layer
       ├─ DaymateLauncher       default home; large microphone control
       ├─ DaymateVoiceService   foreground voice service
       ├─ DaymateSpeech         ASR + TTS adapter interfaces
       ├─ DaymateNLU            intent parsing, clarification, planner
       ├─ DaymateActions        app launch + safe everyday actions
       ├─ DaymateTasks          reminders/tasks; local SQLite/Room
       ├─ DaymatePrivacy        local data controls and mic indicators
       ├─ DaymateAccessibility  large text, high contrast, screen-reader support
       └─ DaymateSettings       voice, language, privacy, accessibility settings
```

### Architectural rules

- Keep app modules separate from platform overlays.
- Start with adapter interfaces for ASR/TTS/NLU; allow mock implementations in tests.
- Store task/reminder data locally by default.
- Clarify low-confidence commands.
- Require confirmation for sensitive actions.
- Use an allow-list of supported actions; avoid arbitrary automation.
- Keep Hindi, English, and Hinglish resources modular.
- Do not call an Android app a complete OS; only a source-built, signed image with DAYMATE integrated is the OS deliverable.

## 4. Recommended VirtualBox target

Use only after approval:

| Setting | Value |
|---|---|
| VM name | `DAYMATE-DEV` |
| OS type | Linux 2.6 / 3.x / 4.x / 5.x (64-bit) |
| Firmware | BIOS first |
| RAM | 2048 MB initially |
| CPUs | 2 |
| Graphics | VMSVGA, 3D acceleration off |
| Disk | 16 GB dynamic VDI |
| Audio | Intel HD Audio |
| Network | NAT; Bridged/Host-only only if needed for ADB |
| Optical | Existing ISO attached read-only |

Hyper-V/VBS is active on the host and must be addressed if 64-bit boot fails or performance is poor. No boot test has been run.

## 5. Development roadmap

### Phase 0 — Approval gate

- Approve this roadmap.
- Choose prototype base and future product base.
- Choose local vs remote platform build.
- Choose Hyper-V/VBS strategy.
- Choose project build storage location (D: or F:).

### Phase 1 — Baseline VM validation

- Create new VM only after approval.
- Attach existing ISO read-only.
- Boot Live mode.
- Verify display, input, audio, network, storage, ADB connectivity.
- Test installation into a separate VDI.
- Capture logs and a clean snapshot.
- Do not modify the ISO.

### Phase 2 — App-level prototype

- Create API 28+ Android project.
- Implement large microphone button and accessible home UI.
- Add Hindi, English, Hinglish resources.
- Add speech adapters with mocks first.
- Add intent routing, clarification, confirmation, and action allow-list.
- Add local tasks/reminders storage.
- Add privacy controls.
- Install via ADB and test. Clearly label this as an app prototype.

### Phase 3 — Accessibility hardening

- Large text mode.
- High-contrast mode.
- Screen-reader/focus-order testing.
- Visual feedback and captions for voice errors.
- Manual accessibility checklist.

### Phase 4 — Source-level integration

- Obtain Android-x86 source only after approval.
- Add DAYMATE apps to `packages/apps/`.
- Set default launcher, boot receiver, permissions, settings.
- Add framework/resource overlays where necessary.
- Replace development defaults for release builds.
- Build `iso_img` for `android_x86_64`.

### Phase 5 — Voice, privacy, and performance validation

- Evaluate offline/local ASR and TTS.
- Test Hindi, English, Hinglish command fixtures.
- Test unclear commands and sensitive-action confirmation.
- Measure latency and accuracy.
- Audit local storage and data deletion behavior.

### Phase 6 — Release validation

- Fresh VM boot from custom ISO.
- Install-to-disk test.
- Regression matrix using VM snapshots.
- Security review: no `test-keys`, no `ro.debuggable=1`, no unnecessary network access.
- Generate checksums and release notes.

## 6. Expected final deliverables

| Deliverable | Format |
|---|---|
| DAYMATE OS image | `DAYMATE-OS-<version>-x86_64.iso`, hybrid BIOS/UEFI, SHA-256 checksummed |
| Source repository | Git repo with manifest, patches, and history |
| System apps | APKs and source under `packages/apps/` |
| Build scripts | Shell scripts / Makefile targets |
| VM test template | `.vbox` file or `VBoxManage` creation script |
| Documentation | `ARCHITECTURE.md`, `BUILD.md`, `INSTALL.md`, `TEST_REPORT.md`, `PRIVACY.md`, `RELEASE_NOTES.md` |
| Test artifacts | Logs, screenshots, command fixtures, accessibility results |
| Signing material | Release keys stored securely, never committed |
| Release manifest | `SHA256SUMS`, version, source revision, build date |

The final ISO must be rebuilt from source with DAYMATE components, not a renamed copy of the existing ISO.

## 7. Decisions requiring your approval

1. **Android base:** keep Android 9 `pie-x86` for product work, or move to a newer branch such as `r-x86`.
2. **Prototype boundary:** confirm that Phase 2 is an app prototype, not a complete OS.
3. **VirtualBox:** approve creating a new VM and, if needed, changing Hyper-V/VBS behavior.
4. **Build location:** approve D: or F: for source/build storage.
5. **Build strategy:** local build or remote build host.
6. **Downloads:** approve specific SDK/JDK/source/model downloads when the relevant phase starts.
7. **System-wide installs:** approve separately before any are performed.
8. **Credentials/signing keys:** approve explicitly when release signing becomes necessary.
9. **Wispr Flow MCP:** approve any separate MCP setup before changing configuration; no changes have been made.

## 8. Current stop point

Inspection and reporting are complete. No ISO modification, major download, OS build, VM creation, credential generation, or system configuration change has been performed.

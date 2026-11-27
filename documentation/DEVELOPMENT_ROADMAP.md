# DAYMATE OS Development Roadmap

**Phase:** Phase 0 complete; Phase 1 not started  
**Date:** 2026-11-27  
**Rule:** Never skip a failed quality gate.

## 1. Current position

Phase 0 inspected the existing project, documentation, host environment, Android 16 AOSP sources, x86_64 feasibility, offline voice candidates, performance strategy, and dependency/license constraints.

Phase 0 did not:

- download the AOSP source tree;
- install SDK/build tools;
- build Android;
- create or modify VMs;
- modify the Android 9 ISO;
- generate keys, passwords, tokens, or certificates;
- change system-wide configuration.

The next action is user approval and decisions, not implementation.

## 2. Phase gate overview

| Phase | Name | Pass condition |
|---|---|---|
| 0 | Inspection and feasibility | Reports complete; user approves foundation |
| 1 | Source and build foundation | Unmodified Android 16 x86_64 baseline boots and is validated |
| 2 | DAYMATE system shell | Functional adaptive desktop/tablet shell |
| 3 | Voice infrastructure | Offline voice input and output work reliably |
| 4 | Intelligence | Common commands work safely offline |
| 5 | System integrations | Useful everyday operations work by voice/touch |
| 6 | Accessibility and security | No known critical blockers |
| 7 | Optimisation | Meets documented performance budget |
| 8 | ISO and release | Verified release candidate |

## 3. Phase 0 — Inspection and feasibility

### Completed

- inspected existing project and documentation;
- preserved existing ISO as reference;
- inspected host environment statically;
- identified Android 16 stable baseline `android-16.0.0_r4`;
- identified API 36 requirement;
- reviewed official AOSP build flow;
- distinguished Cuttlefish/emulator targets from physical PC targets;
- identified `android16-6.12` kernel family;
- evaluated Android-x86 as older PC ISO reference;
- evaluated offline voice engine candidates;
- created this roadmap and the other Phase 0 reports.

### Required approval before continuing

- exact AOSP tag;
- build strategy;
- source/build storage location;
- initial x86_64 validation target;
- PC ISO port strategy;
- VM strategy and host virtualization handling;
- approved downloads;
- model/engine shortlist for benchmarking;
- signing/verified boot policy when relevant.

## 4. Phase 1 — Source and build foundation

### Goal

Build and boot an unmodified Android 16 baseline on an approved x86_64 target.

### Important reality

AOSP x86_64/Cuttlefish targets are not physical PC ISOs. Phase 1 should first prove the Android 16 build and boot baseline, then separately establish the PC kernel/boot/ISO path.

### Tasks

1. approve and record exact source tag and manifest hash;
2. choose build host;
3. choose build location, likely D: or F:;
4. install/build tools only with approval;
5. sync Android 16 source;
6. sync or select kernel baseline;
7. build unmodified AOSP x86_64 target;
8. boot in an approved virtual environment;
9. validate display, input, audio, storage, network, and ADB;
10. record baseline performance;
11. document failures and fixes.

### Suggested first targets for evaluation

```text
aosp_x86_64-<variant>
aosp_cf_x86_64_<form>-<variant>
```

Exact lunch choices must be confirmed from the synced source.

### Pass condition

A functioning Android 16 x86_64 baseline boots and key hardware interfaces are validated in the approved environment.

### Gate

Do not begin DAYMATE system shell integration until the baseline passes.

## 5. Phase 1A — PC boot/ISO foundation

This may run inside Phase 1 or immediately after it, depending on approval.

### Goal

Establish a reproducible PC boot and ISO path for Android 16.

### Tasks

1. study Android-x86 `android_x86_64` and `iso_img` implementation as reference only;
2. port or adapt required device/product files to Android 16;
3. integrate `android16-6.12` x86_64 kernel and config fragments;
4. integrate initramfs, fstab, boot parameters, and installer scripts;
5. add GRUB2/UEFI and BIOS boot assets as needed;
6. generate a test ISO only after approval;
7. boot the test ISO in a VM;
8. test live boot and install-to-disk;
9. capture logs and checksum;
10. document hardware limitations.

### Pass condition

A generated Android 16-based test ISO boots through its actual PC boot path and installs into a test disk.

## 6. Phase 2 — DAYMATE system shell

### Goal

Create the functional DAYMATE system experience on top of the baseline.

### Tasks

- create DAYMATE product configuration;
- add launcher, shell, SystemUI integration, and settings;
- implement desktop mode: taskbar, launcher, quick settings, notification centre, shortcuts, multitasking;
- implement tablet mode: navigation rail/bar, larger controls, responsive panes;
- implement one adaptive component library;
- add keyboard, mouse, touchscreen, and focus behavior;
- integrate microphone status into shell;
- add reduced-motion and high-contrast foundations;
- set DAYMATE apps as defaults where appropriate.

### Pass condition

The DAYMATE shell is usable with keyboard, mouse, and touch and adapts between desktop and tablet layouts.

## 7. Phase 3 — Voice infrastructure

### Goal

Make offline voice input and output work reliably.

### Tasks

- implement push-to-talk first;
- add visible listening, cancel, and stop states;
- add local wake word with enable/disable and mic indicator;
- add VAD adapter;
- benchmark and integrate offline ASR adapter;
- add language/locale detection;
- add offline TTS adapter;
- add mic privacy controls;
- test with network disabled;
- measure latency, RAM, CPU, and false activations.

### Pass condition

Offline voice input and spoken output work reliably in the approved test environment, with explicit mic controls.

## 8. Phase 4 — Intelligence

### Goal

Make common voice commands work safely offline.

### Tasks

- implement deterministic NLU and intent registry;
- add entity extraction for apps, notes, times, reminders, and media;
- add context manager;
- add action planner;
- add typed action registry;
- add permission checker;
- add confirmation manager;
- add cancellation and clarification flows;
- add English and Hindi command fixtures;
- keep Hinglish separate until measured.

### Pass condition

Common commands execute safely offline; low-confidence commands ask for clarification; consequential actions require confirmation.

## 9. Phase 5 — System integrations

### Goal

Make DAYMATE useful in everyday operations.

### Tasks

- app open/search;
- notes;
- tasks;
- reminders and alarms;
- supported notification reading with consent;
- message preparation and confirmed send workflow where supported;
- supported calling workflow with confirmation;
- system settings navigation;
- approved file reading;
- media controls.

### Pass condition

Everyday operations work through both voice and touch, with no silent sensitive actions.

## 10. Phase 6 — Accessibility and security

### Goal

Remove critical accessibility and security blockers.

### Tasks

- large text;
- high contrast;
- focus indicators;
- screen-reader semantics;
- spoken navigation;
- captions and visual voice errors;
- reduced motion;
- permissions review;
- microphone handling review;
- local data retention and deletion review;
- SELinux and IPC review;
- update verification review;
- recovery and rollback plan.

### Pass condition

No known critical accessibility or security blocker remains.

## 11. Phase 7 — Optimisation

### Goal

Meet the documented performance budget.

### Tasks

- measure idle RAM, CPU, GPU, boot time, app launch, voice latency, and image size;
- profile with Perfetto and relevant Android tools;
- reduce unnecessary services;
- lazy-load models;
- tune Compose recomposition;
- test memory pressure;
- recheck stability;
- document every regression fix.

### Pass condition

Measured results meet the baseline-derived budget agreed after Phase 1.

## 12. Phase 8 — ISO and release

### Goal

Produce a verified release candidate.

### Tasks

- integrate final DAYMATE product;
- build final x86_64 image;
- assemble bootable ISO;
- verify bootloader and image integrity;
- test clean boot;
- test install-to-disk;
- test offline behavior;
- test recovery;
- generate SHA-256 checksum;
- create release notes, security notes, installation guide, recovery guide, hardware compatibility report, and test report.

### Pass condition

A fresh boot and install from the generated ISO pass all release tests.

## 13. Approval register

The following decisions are still required:

| # | Decision |
|---|---|
| 1 | Approve `android-16.0.0_r4` or another API 36 Android 16 tag |
| 2 | Approve local vs remote build strategy |
| 3 | Approve D: or F: as source/build location |
| 4 | Approve initial x86_64 validation target |
| 5 | Approve PC ISO port strategy |
| 6 | Approve VM creation and host virtualization approach |
| 7 | Approve specific downloads and tools for Phase 1 |
| 8 | Approve benchmark shortlist for voice engines |
| 9 | Approve signing/verified boot plan before any keys or certificates are considered |
| 10 | Approve final release criteria before calling any ISO a DAYMATE OS release |

## 14. Stop point

Phase 0 is complete. Development stops here until explicit approval for Phase 1 is given.

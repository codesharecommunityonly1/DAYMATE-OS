# DAYMATE OS

**DAYMATE OS** is a planned, Android 16 AOSP-based operating system for x86_64 PCs. The goal is a genuine bootable PC ISO built from source, with an offline-first, voice-first, adaptive and accessible desktop experience.

> **Current stage:** planning and feasibility.  
> No AOSP source has been synchronized, no operating system has been built, no ISO has been produced, and no performance or compatibility result has been measured.

## Project direction

DAYMATE OS is not an Android app, a launcher replacement, or a visual mockup. The intended final deliverable is a complete Android-based PC operating system with DAYMATE components integrated into an Android product configuration.

Planned characteristics:

- **Android foundation:** Android 16 AOSP, API 36, x86_64.
- **PC target:** a real bootable ISO for ordinary x86_64 computers.
- **Offline-first:** core voice, notes, tasks, reminders, settings navigation and local actions must work without a network.
- **Voice-first, not voice-only:** push-to-talk first, optional local wake word second, offline speech recognition and offline text-to-speech.
- **Adaptive interface:** one system shell that adapts to desktop, tablet, touch, keyboard and mouse use.
- **Accessibility-first:** large text, high contrast, focus indicators, spoken navigation, captions, reduced motion and clear microphone controls.
- **Safety-first:** allowlisted typed actions, permission checks, confirmation for consequential actions, clarification on low confidence, and no arbitrary AI shell commands.

## Current foundation decisions

The current planning baseline freezes the platform at:

```text
AOSP tag:          android-16.0.0_r4
Manifest revision: refs/tags/android-16.0.0_r4
Build ID:          BP4A.251205.006
API level:         36
Security patch:    2025-12-05
Kernel family:     android16-6.12
```

Any change to the Android version, tag or security patch level requires a new explicit decision.

## Development approach

The plan uses two separate targets:

1. **Validation target:** Cuttlefish x86_64 Android 16 for framework and build validation.
2. **Shipping target:** a custom `daymate_x86_64` PC product with its own kernel configuration, boot chain, installer and ISO.

A Cuttlefish image is a development test device and is not presented as the final DAYMATE OS PC operating system.

## Repository contents

This repository currently contains planning documentation only.

```text
README.md
.gitignore
documentation/
```

Key documents:

| Document | Purpose |
|---|---|
| `documentation/DAYMATE_ARCHITECTURE.md` | Logical architecture and safety model |
| `documentation/ANDROID16_SOURCE_ANALYSIS.md` | Android 16 tag, manifest, x86_64 products and kernel research |
| `documentation/X86_64_FEASIBILITY.md` | PC boot, kernel, hardware and ISO feasibility |
| `documentation/VOICE_ENGINE_EVALUATION.md` | Offline voice engine candidate evaluation |
| `documentation/PERFORMANCE_STRATEGY.md` | Measurement process and provisional performance targets |
| `documentation/DEPENDENCY_AND_LICENSE_REPORT.md` | Dependency, download and license constraints |
| `documentation/DEVELOPMENT_ROADMAP.md` | Phase gates and long-term implementation order |
| `documentation/PHASE_1_EXECUTION_PLAN.md` | Final Phase 1 technical execution plan |
| `documentation/PHASE_1_DECISIONS.md` | Phase 1 approval register and authorization boundary |

## Current authorization boundary

Phase 1 implementation is paused. The registered decisions approve planning and technical direction only.

Not currently authorized:

- AOSP source synchronization or downloads;
- package installation or system configuration changes;
- builds or compilation;
- VM creation or modification;
- PC ISO development;
- DAYMATE shell or voice implementation;
- generation of keys, credentials, certificates or tokens.

## Safety and privacy

DAYMATE OS is intended to work without mandatory accounts or cloud services for core behavior. Microphone use must always be visible and user-controlled. The final system must preserve Android's permission model and SELinux enforcing mode. Performance, boot-time, accuracy and compatibility claims will be published only when supported by repeatable measurements.

## License note

This repository contains project planning documentation. AOSP, kernel, bootloader, voice engine, model and asset licenses must be reviewed individually before any release artifact is produced. See `documentation/DEPENDENCY_AND_LICENSE_REPORT.md` for the current dependency and license register.

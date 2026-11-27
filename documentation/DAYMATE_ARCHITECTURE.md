# DAYMATE OS Architecture

**Phase:** Phase 0 — proposal only  
**Date:** 2026-11-27  
**Target:** Android 16 AOSP, API 36, x86_64 PC, offline-first, voice-first, adaptive interface  
**Status:** No source download, build, VM change, ISO change, or credential generation was performed.

## 1. Architecture goal

DAYMATE OS is a complete Android-based operating system distribution, not an ordinary Android app, launcher replacement, or visual mockup. The final deliverable must be a genuine x86_64 bootable ISO built from source, with DAYMATE components integrated into an Android product configuration.

The design has one adaptive system shell. Desktop, tablet, and accessibility modes are layout and behavior configurations of the same platform, not three separate products.

## 2. guiding principles

1. **AOSP foundation:** Use Android 16 AOSP as the platform base. Do not use Android 9 as the final base.
2. **Offline-first:** Core voice, tasks, notes, reminders, settings navigation, and local actions must work without a network.
3. **Voice-first but not voice-only:** Push-to-talk and wake word are primary inputs; touch, keyboard, and mouse remain first-class.
4. **One adaptive shell:** Layouts respond to window size, screen size, density, orientation, input devices, and accessibility settings.
5. **Safety before automation:** Actions go through a typed allow-list. Low confidence triggers clarification. Consequential actions require confirmation.
6. **Modular implementation:** Keep engine adapters replaceable so speech, NLU, and TTS engines can be benchmarked and swapped.
7. **Lean system:** Avoid duplicate services, unnecessary preinstalled apps, large always-loaded models, and heavy visual effects.
8. **Android security preserved:** SELinux, permissions, sandboxing, and verified update principles remain intact.
9. **No credentials by default:** Signing keys, keystores, passwords, tokens, and certificates are generated only after explicit approval.

## 3. Proposed logical architecture

This is a logical map. It does not authorize restructuring the AOSP repository arbitrarily.

```text
DAYMATE-OS/
├── platform/
│   ├── aosp/                         # Android 16 AOSP source tree
│   ├── device/daymate/x86_64/        # DAYMATE product and device config
│   ├── kernel/                       # android16-6.12 common kernel + config fragments
│   ├── vendor/daymate/               # HAL/firmware/model integration, if required
│   └── product/daymate/              # Product packages, overlays, default apps
├── system/
│   ├── daymate-shell/                # Adaptive shell coordination
│   ├── daymate-launcher/             # Home, app grid, desktop shortcuts
│   ├── daymate-system-ui/            # Taskbar, quick settings, notification centre
│   ├── daymate-settings/             # Voice, language, privacy, accessibility settings
│   ├── daymate-lockscreen/           # Lock screen integration, if required
│   └── daymate-accessibility/        # Large text, high contrast, spoken navigation
├── intelligence/
│   ├── voice-service/                # Foreground voice service lifecycle
│   ├── wake-word/                    # Local wake word adapter
│   ├── voice-activity/               # VAD adapter
│   ├── speech-recognition/           # Offline ASR adapter
│   ├── language-detection/           # Local language / locale selection
│   ├── nlu/                          # Deterministic intent parser + optional model
│   ├── context-manager/              # Local conversation and user context
│   ├── action-planner/               # Intent to typed action mapping
│   ├── safety-controller/            # Confidence, confirmation, cancellation
│   └── text-to-speech/               # Offline TTS adapter
├── services/
│   ├── action-engine/                # Typed action registry and executors
│   ├── task-manager/                 # Tasks and reminders, local storage
│   ├── notification-manager/         # Approved notification reading
│   ├── privacy-manager/              # Mic state, data retention, controls
│   ├── model-manager/                # Model install/update/removal
│   └── update-manager/               # User-approved OS/model updates
├── applications/
│   ├── daymate-assistant/
│   ├── daymate-notes/
│   ├── daymate-tasks/
│   ├── daymate-files/
│   └── daymate-browser/
├── boot/
│   ├── uefi/                         # UEFI/GRUB integration
│   ├── grub/
│   ├── init/                         # Initramfs / boot scripts
│   └── recovery/
├── models/
│   ├── wake-word/
│   ├── speech/
│   ├── language/
│   └── tts/
├── security/
├── tests/
├── build/
└── documentation/
```

## 4. Physical AOSP mapping

| Logical area | Likely AOSP location | Notes |
|---|---|---|
| DAYMATE system apps | `packages/apps/Daymate*` | Kotlin/Compose apps with Android.bp/Gradle boundary as appropriate |
| System shell services | `packages/apps/DaymateShell`, `frameworks/base` overlays where necessary | Avoid framework changes unless a stable public API is insufficient |
| Product config | `device/daymate/x86_64/`, `product/daymate/` | `AndroidProducts.mk`, product.mk, permissions, overlays, packages |
| Kernel config | `kernel/common` branch `android16-6.12` | Maintain defconfig fragments; do not fork blindly |
| Models | `vendor/daymate/models` or an approved data partition path | License and checksum tracking required |
| Boot/ISO assets | `device/daymate/x86_64/boot/`, `grub/`, installer scripts | PC boot path must be built and tested, not inferred from emulator output |
| Tests | `tests/daymate/` | Unit, instrumentation, command fixtures, performance traces |
| Build scripts | `build/daymate/` | Reproducible build entry points and release manifest generation |

## 5. Platform layers

```text
Android 16 AOSP / API 36
├── ART, Binder, framework, system services
├── SurfaceFlinger, input, audio, power management
├── SELinux, permissions, keystore, verified boot where supported
├── Mainline/APEX modules where compatible with the x86_64 product
└── DAYMATE product layer
    ├── DaymateShell
    ├── DaymateVoiceService
    ├── DaymateActionEngine
    ├── DaymateSettings
    └── Daymate applications
```

AOSP provides the base operating system. DAYMATE adds a custom product, system apps, resources, default configurations, local intelligence, and an x86_64 PC boot/install path.

## 6. Adaptive interface design

### 6.1 One shell, multiple layouts

Use window size classes and window adaptive information from Android/Compose where available:

- compact width: phone-like layout, bottom navigation, single pane;
- medium width: tablet-style navigation rail or bar;
- expanded width: desktop-style taskbar, multi-pane layout, resizable windows where supported.

Input detection:

- keyboard connected: show shortcuts, focus indicators, keyboard navigation;
- mouse/trackpad connected: hover states, right-click where appropriate, pointer-friendly targets;
- touchscreen: larger hit targets, gesture support;
- accessibility settings enabled: large text, high contrast, reduced motion, screen-reader semantics.

### 6.2 Desktop mode

Components:

- desktop home screen;
- taskbar with search, app shortcuts, microphone status, quick settings, clock;
- application launcher;
- notification centre;
- status area;
- app switching and multitasking;
- desktop shortcuts;
- keyboard and mouse support.

### 6.3 Tablet mode

Components:

- touch-friendly home screen;
- larger controls and spacing;
- navigation rail or bar;
- list-detail and supporting-pane layouts;
- touch-friendly app switching.

### 6.4 Accessibility mode

Requirements:

- large text scale;
- high-contrast theme;
- clear focus indicators;
- screen-reader-compatible semantics;
- spoken navigation feedback;
- large microphone control;
- simple navigation paths;
- adjustable animation and motion;
- captions and visible status for voice errors.

## 7. Voice architecture

```text
Microphone
   |
   v
Voice activation
   +-- Push-to-talk
   +-- Local wake word
   v
Voice activity detection
   v
Offline speech recognition
   v
Language detection / locale selection
   v
NLU + context
   v
Action planner
   v
Permission and safety validation
   v
Typed Android action
   v
Offline TTS response
   v
Visual + spoken accessible feedback
```

### 7.1 Activation

- Push-to-talk is the primary and most privacy-explicit mode.
- Wake word is local and user-controlled.
- Microphone activity must always be visible.
- A privacy mute must stop microphone capture.
- Wake word must be disableable.
- Continuous cloud streaming is forbidden for core behavior.

### 7.2 Engine adapters

DAYMATE will define stable internal interfaces:

```text
WakeWordDetector
VoiceActivityDetector
SpeechRecognizer
LanguageDetector
NluEngine
TextToSpeechEngine
ActionExecutor
```

The first implementation should use deterministic local command handling for common commands, with replaceable ASR/NLU/TTS adapters. Large language models are optional and not part of the core offline action path.

## 8. Intelligence and action engine

### 8.1 Components

- intent classifier;
- entity extraction;
- conversation context;
- action planner;
- typed action registry;
- permission checker;
- confirmation manager;
- action executor;
- response generator.

### 8.2 Initial action categories

| Category | Example | Android mechanism |
|---|---|---|
| Open app | “Open Notes” | PackageManager / Intent |
| Search apps | “Find a calculator” | local app index |
| Notes | “Create a note called shopping list” | DaymateNotes provider |
| Reminders | “Remind me at 5 pm to drink water” | AlarmManager + local database |
| Tasks | “Add task buy milk” | DaymateTasks provider |
| Notifications | “Read my latest notification” | NotificationListenerService with user consent |
| Messages | “Prepare a message to Asha” | draft-only first; send only after confirmation |
| Calls | “Call Asha” | Telecom/Intent with explicit confirmation |
| Settings | “Open Wi-Fi settings” | Settings.Intents |
| Files | “Read my shopping note” | Storage Access Framework / app-scoped data |
| Media | “Pause music” | MediaSession / media controller APIs |

### 8.3 Safety controller

Rules:

- no arbitrary AI-generated shell commands;
- no silent message sending;
- no silent file deletion;
- no bypass of Android permissions;
- all action parameters validated;
- consequential actions require explicit confirmation;
- low confidence produces a clarifying question;
- every action can be cancelled;
- every result has visible and spoken feedback.

## 9. Offline-first model

```text
Local system (mandatory)
├── Offline ASR
├── Local wake word
├── Local NLU / deterministic parser
├── Offline TTS
├── Local database
├── Local reminders
└── Android system APIs

Optional network
├── User-approved model downloads
├── User-approved OS updates
└── Optional external services
```

No mandatory account, no compulsory cloud AI, no required remote speech service, and no required network for core functionality. The system must remain useful with Wi-Fi and Ethernet disabled.

## 10. Data and privacy

- Store tasks, notes, reminders, and local conversation context on-device.
- Give users controls to clear voice history, model cache, and conversation context.
- Show microphone state explicitly.
- Keep data inside app-private storage or a clearly documented local provider.
- Do not upload audio or transcripts by default.
- Optional update/network features require explicit opt-in.
- Data deletion behavior must be tested before release.

## 11. Security model

- Preserve SELinux enforcement.
- Use least-privilege system services.
- Use Android permissions for microphone, notifications, contacts, phone, and storage-related actions.
- Use bounded, validated Binder IPC.
- Do not disable platform security to simplify integration.
- Verify updates and model downloads before installation.
- Use release signing only after explicit approval of key generation and storage.
- Do not expose secrets in source, logs, docs, or test fixtures.

## 12. Android 16 feature evaluation

| Feature | DAYMATE relevance | Decision |
|---|---|---|
| Adaptive layouts / WindowSizeClass | Directly needed for desktop/tablet | Adopt as foundation |
| Predictive back | Better navigation on touch and large screens | Adopt with AndroidX Activity APIs |
| Progress-centric notifications | Useful for updates/model downloads | Evaluate in Phase 5, optional |
| Improved accessibility APIs | Core requirement | Adopt where stable |
| Outline text for contrast | Accessibility benefit | Evaluate low-cost inclusion |
| Richer haptics | Hardware-dependent | Optional only |
| Adaptive refresh rate | Hardware-dependent | Evaluate later |
| System-triggered profiling | Performance validation | Use after baseline tooling works |
| CPU/GPU headroom APIs | Optional performance tuning | Do not depend on for core behavior |
| Mainline/APEX modules | Platform modularity | Use where compatible with target |

No preview-only or experimental API is a mandatory foundation.

## 13. Build and release shape

```text
Android 16 AOSP source
   + DAYMATE device/product config
   + android16-6.12 x86_64 kernel integration
   + DAYMATE system apps and resources
   + boot/GRUB/UEFI/installer integration
   + offline models with license records
       |
       v
unmodified baseline build -> DAYMATE build -> test ISO -> verified release ISO
```

Release outputs must include:

- bootable x86_64 ISO;
- SHA-256 checksum;
- source revision and build manifest;
- build instructions;
- installation and recovery instructions;
- hardware compatibility report;
- security notes;
- test report;
- release notes.

## 14. Key architectural risks

| Risk | Impact | Mitigation |
|---|---|---|
| AOSP does not produce a PC installer ISO | Major | Port or adapt a PC ISO build path; Phase 1 feasibility gate |
| Android-x86 official docs stop at Android 11 | Major | Treat Android-x86 as reference, not a drop-in Android 16 base |
| Host RAM/CPU insufficient | Major | Remote build host or hardware upgrade decision |
| PC hardware HAL/firmware gaps | High | Start in VM, expand hardware matrix gradually |
| Offline Hindi/Hinglish accuracy uncertain | High | Benchmark before claiming support |
| Large models hurt responsiveness | High | Deterministic core path, lazy loading, quantized candidates |
| Signing/verified boot on PC is non-trivial | High | Define bootloader strategy before release |
| Accessibility may be added too late | Medium | Include from system shell design start |

## 15. Current decision boundary

Phase 0 approves only the architecture proposal. It does not authorize source sync, builds, VM creation, downloads of large artifacts, ISO modification, or signing material generation.

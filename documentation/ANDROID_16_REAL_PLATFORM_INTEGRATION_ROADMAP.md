# DAYMATE OS — Android 16 Real Platform Integration Roadmap

**Date:** 2026-11-27  
**Status:** Planning-only roadmap. No implementation, AOSP sync, install, build, VM change, signing, commit or push was performed as part of producing this document.

This roadmap is the transition plan from the current platform-neutral Kotlin/Rust foundation to a genuine Android 16 AOSP-based x86_64 PC operating system.

---

## 1. Existing code assessment

### Core conflict resolution — required decision

There are three overlapping cores. The proposed Android architecture resolves them as follows, **without deleting or moving anything now**:

1. **`DAYMATE OS_code/daymate/core/src/main/kotlin/com/daymate/core/`**
   - Becomes the **single canonical runtime decision core** for Android. It is already the core used by `VoiceCoreBridge` and `SystemTestRunner`. It will run inside a DAYMATE system service/app process.

2. **`DAYMATE OS_code/daymate/core/src/*.rs`**
   - Retained as a hardened native reference implementation, **not shipped in the first Android product**. If needed later, it can be exposed behind the same AIDL interface through a JNI/native service, but only one core implementation will be authoritative at runtime at a time.

3. **`DAYMATE OS_code/daymate/core-kotlin/`**
   - Frozen as reference-only under `com.daymate.reference.core`. It must not be imported by Android product code, voice integration, or system services. No runtime APK/AIDL/Binder consumer may depend on it.

This avoids three competing authorities, duplicate confirmation ledgers, and divergent security policy behavior.

### Reusable module assessment

#### Canonical core

- **`daymate/core/src/main/kotlin/com/daymate/core/*`**
  - **Responsibility:** typed actions, registry, validator, safety/confirmation, one-time receipts, dispatcher, context, strict JSON config.
  - **Future Android integration point:** `frameworks/base/services/.../daymate/` system service or a privileged system app; exposed through AIDL as `IDaymateCore`.
  - **Adaptation:** direct reuse of logic; new Android adapters for confirmations, settings, app handlers, notifications, and persistence.
  - **Permissions/security:** signature-only binder API; service runs as system UID; no dangerous permissions in the core itself; confirmations must come from trusted UI, not voice.
  - **Depends on:** `voice/integration`, Android handler adapters, Android keystore/persistence adapters.

- **`daymate/core/src/*.rs`**
  - **Responsibility:** native typed policy engine, receipt/confirmation ledger, strict config, redacted audit.
  - **Future Android integration point:** optional native `libdaymate_core.so` behind JNI or a native Binder service.
  - **Adaptation:** rewrite/build integration required; not part of first Android product.
  - **Permissions/security:** would require strict SELinux domain, isolated service, no direct app access.
  - **Depends on:** `Cargo.toml`, Rust toolchain, JNI/AIDL boundary.

- **`daymate/core-kotlin/`**
  - **Responsibility:** earlier standalone reference core.
  - **Future Android integration point:** none in runtime.
  - **Adaptation:** reference only; no runtime reuse.
  - **Permissions/security:** must remain outside shipped product.
  - **Depends on:** nothing in the proposed runtime.

#### Voice

- **`voice/pipeline`**
  - **Responsibility:** turn orchestration: privacy gate, activation, ASR, language, intent, safety, plan.
  - **Integration point:** `packages/apps/DaymateVoice` or voice system service.
  - **Adaptation:** direct reuse; replace `AudioFrame` producer with `AudioRecord`/`RecognitionService` adapter.
  - **Permissions/security:** `RECORD_AUDIO`, foreground service microphone, privacy indicator, no network by default.
  - **Depends on:** `voice/asr`, `voice/context`, `voice/language`, `voice/nlu`, `voice/safety`, `voice/planner`.

- **`voice/context`**
  - **Responsibility:** activation policy, privacy policy, conversation/session state.
  - **Integration point:** voice service session manager.
  - **Adaptation:** direct reuse; bind activation to real PTT button, keyboard shortcut, or `AlwaysOnHotwordDetector`.
  - **Permissions/security:** user opt-in for wake word; local-only default; retention policy must bind to real deletion logic.
  - **Depends on:** settings, input events, sound trigger/voice interaction service.

- **`voice/audio`**
  - **Responsibility:** `AudioFrame`, capture/render adapter contracts.
  - **Integration point:** Android audio capture/rendering adapter.
  - **Adaptation:** interfaces reusable; implementations must be written against `AudioRecord`, `AAudio`, `AudioTrack`, `AudioManager`.
  - **Permissions/security:** `RECORD_AUDIO`, microphone foreground service, audio focus, privacy dot/notification.
  - **Depends on:** Android Audio HAL and audio focus policy.

- **`voice/asr`**
  - **Responsibility:** offline ASR adapter contract, engine registry, explicit unavailable result.
  - **Integration point:** `android.speech.RecognitionService` implementation in `packages/apps/DaymateVoice`.
  - **Adaptation:** interface direct reuse; real local engine adapter required.
  - **Permissions/security:** engine/model approval, model files on read-only partition, no cloud fallback unless separately approved.
  - **Depends on:** approved offline recognition engine/model, audio adapter, language detector.

- **`voice/tts`**
  - **Responsibility:** synthesis adapter contract and unavailable result.
  - **Integration point:** `TextToSpeech.Engine`/`TtsService` system engine.
  - **Adaptation:** interface direct reuse; real local voice adapter required.
  - **Permissions/security:** model/voice data approval, no network synthesis by default.
  - **Depends on:** approved offline TTS engine/voices, audio render adapter.

- **`voice/vad`**
  - **Responsibility:** energy-based voice activity detection.
  - **Integration point:** front-end stage in voice service.
  - **Adaptation:** direct reuse as fallback; real VAD should be part of chosen ASR engine.
  - **Permissions/security:** operates only on audio already lawfully captured.
  - **Depends on:** `voice/audio`.

- **`voice/wakeword`**
  - **Responsibility:** wake-word contract and threshold RMS gate.
  - **Integration point:** `AlwaysOnHotwordDetector`/Sound Trigger HAL where available; software detector as fallback.
  - **Adaptation:** interface reuse; real detector required; RMS gate is not speech recognition.
  - **Permissions/security:** explicit opt-in, `MANAGE_VOICE_KEYPHRASES`/signature-level voice interaction permissions, visible privacy indicator.
  - **Depends on:** sound trigger HAL or always-on foreground service, approved model.

- **`voice/language`**
  - **Responsibility:** deterministic English/Hindi/Hinglish detection heuristics.
  - **Integration point:** pre-ASR/post-ASR language routing inside voice service.
  - **Adaptation:** direct reuse as fallback; replace/augment with engine LID if approved.
  - **Permissions/security:** none directly; language data is user content and must be redacted from logs.
  - **Depends on:** `voice/pipeline`.

- **`voice/nlu`**
  - **Responsibility:** rule-based intent parser and fixtures.
  - **Integration point:** local NLU stage.
  - **Adaptation:** direct reuse for fixed commands; real semantic NLU later if approved.
  - **Permissions/security:** fixed-confidence values are not calibrated; must remain bounded and fail closed.
  - **Depends on:** `voice/language`, `voice/safety`, `voice/planner`.

- **`voice/planner`**
  - **Responsibility:** closed-set planned actions.
  - **Integration point:** voice-to-core planning boundary.
  - **Adaptation:** direct reuse; extend allow-list only with reviewed actions.
  - **Permissions/security:** no direct side effects; all actions go through canonical core.
  - **Depends on:** `voice/nlu`, `voice/integration`.

- **`voice/safety`**
  - **Responsibility:** voice safety gate, forbidden tokens, confirmation requirements.
  - **Integration point:** mandatory gate before planning and again before dispatch.
  - **Adaptation:** direct reuse; add Android-local checks for app/package permissions.
  - **Permissions/security:** fail closed; settings control and shell-like commands remain rejected.
  - **Depends on:** `voice/nlu`, canonical core safety.

- **`voice/action_engine`**
  - **Responsibility:** receipt-bound typed execution boundary.
  - **Integration point:** system service executor or privileged app adapter.
  - **Adaptation:** reuse receipt checks; replace test authorities with canonical authority adapter.
  - **Permissions/security:** no execution without canonical receipt; deny-all default remains.
  - **Depends on:** canonical core, `voice/integration`.

- **`voice/integration`**
  - **Responsibility:** maps `PlannedAction` to canonical `DaymateAction`, handles confirmation hand-off.
  - **Integration point:** bridge between voice service and `IDaymateCore`.
  - **Adaptation:** direct reuse; replace in-process calls with AIDL/Binder calls.
  - **Permissions/security:** signature-only binder; voice requester cannot confirm; confirmation UI must be trusted.
  - **Depends on:** canonical core, `voice/*`, SystemUI confirmation UI.

#### Applications and desktop models

- **`apps/assistant`** → Assistant system app model; adapter to conversation UI/service; depends on voice/core.
- **`apps/notes`** → Notes app with `Room`/`ContentProvider` adapter; permission: app-scoped storage.
- **`apps/tasks`** → Tasks app with persistence adapter; same storage boundary.
- **`apps/files`** → Files app/permission-aware file browser; scoped storage, no unrestricted raw disk access by default.
- **`apps/browser`** → Browser policy model; either separate app or policy in default browser; INTERNET needs explicit approval because project is offline-first.
- **`apps/settings`** → DAYMATE Settings screens integrated into AOSP `Settings` via overlay/intent; `WRITE_SECURE_SETTINGS` only if signature-level system code.
- **`apps/launcher`** → Launcher3-derived app drawer/recent apps/keyboard navigation model; default-home role.
- **`apps/app_store`** → local/offline app repository policy; `INSTALL_PACKAGES`/`REQUEST_INSTALL_PACKAGES` signature or user confirmation.
- **`apps/calculator`, `apps/clock`, `apps/calendar`, `apps/media`** → direct domain-model reuse in respective Android apps; calendar/media need `READ_CALENDAR`, media permissions.
- **`apps/accessibility_tools`** → accessibility toolkit model; bind to real `AccessibilityService`; `BIND_ACCESSIBILITY_SERVICE`.

#### Platform-neutral desktop/shell

- **`daymate/accessibility`** → preference model; adapt to `Settings.Secure` and `AccessibilityManager`.
- **`daymate/design`** → design tokens/contrast; direct reuse in Jetpack Compose/Views resource generation.
- **`daymate/launcher`**, **`daymate/shell`** → launcher/shell layout policies; adapt to Launcher3 and SystemUI taskbar.
- **`daymate/systemui`** → confirmation/status bridge; adapt to SystemUI overlay/plugin and trusted confirmation UI.
- **`daymate/notifications`**, **`daymate/quicksettings`**, **`daymate/lockscreen`** → policy models; adapt to `NotificationManager`, SystemUI tiles, keyguard.
- **`daymate/services`** → service registry model; replace with real `SystemServer` registration/AIDL service names.
- **`daymate/settings`** → settings preferences model; persist via Android `SharedPreferences`/`DeviceConfig` with signature protection.

#### Device, graphics, security, boot, installer, build tooling

- **`device/configuration`, `device/product`, `device/sepolicy`** → mostly **rewrite** into AOSP `device/daymate/daymate_x86_64/*.mk`, `Android.bp`, `.te` files; current Kotlin models remain design/validation references.
- **`graphics/*`** → `WindowMetrics`/`AdaptiveLayoutPolicy` reusable as layout policy; `DisplayPolicy`, `LayerStack`, `FrameBudget`, `ThemePalette` need Android `WindowManager`, SurfaceFlinger/HWUI, and resource overlay adapters.
- **`security/permissions`, `security/privacy`, `security/app_security`, `security/boot_security`, `security/selinux`, `security/PrivacyPolicy`** → policy models; rewrite into Android permissions, `Settings.Secure`, package verifier, AVB/dm-verity policy, and SELinux rules.
- **`boot/*`, `kernel/configuration`, `recovery`, `installer/*`** → not runtime Kotlin in Android; rewrite as `init.rc`, kernel config/GKI fragments, `fstab`, recovery UI/update engine flows. Current models remain planning and validation tools.
- **`build/configuration`, `build/iso`, `build/packaging`, `build/validation`** → host-side release tooling; reuse as offline validation, but ISO packaging/release signing must be rewritten as trusted host scripts.
- **`tests/*`** → reusable as host regression suites; Android instrumentation tests must be added separately.
- **`tools/*.py`** → reusable offline verifiers; not Android product code.

---

## 2. Real Android 16 architecture

### Genuine AOSP components vs DAYMATE-created components

| Genuine Android/AOSP components | DAYMATE-created components |
|---|---|
| `build/`, Soong, `Android.bp`, `lunch`, `m` | `device/daymate/daymate_x86_64/` product |
| `frameworks/base`, `frameworks/native` | `IDaymateCore.aidl`, manager/service classes |
| `system/core/init`, `init.rc`, `fstab` | `init.daymate.rc`, DAYMATE properties |
| `system/sepolicy` | `daymatecore.te`, `daymatevoice.te`, `daymatelauncher.te`, file/service contexts |
| `packages/apps/Settings`, `SystemUI`, `Launcher3` | DAYMATE overlays, launcher extension, confirmation UI |
| `hardware/interfaces/audio`, Sound Trigger HAL | Offline ASR/TTS engine adapters |
| `bootable/recovery`, `system/update_engine` | DAYMATE installer/recovery UI and update policy |
| GKI kernel `android16-6.12`, AVB, dm-verity | DAYMATE-signed `vbmeta`, release keys, ISO packaging scripts |
| `packages/modules`, `PermissionController`, `RoleManager` | DAYMATE role defaults and signature permissions |

### Proposed architecture

1. **AOSP source and build system**
   - Frozen branch/tag: `android-16.0.0_r4`, API 36, build `BP4A.251205.006`, kernel `android16-6.12`, x86_64.
   - Use `repo` with an explicit manifest; no broad/unfrozen branch.
   - Build via `source build/envsetup.sh`, `lunch <product>-<release_config>-<variant>`, `m`.
   - Use Soong `Android.bp` for DAYMATE Java/Kotlin libraries, apps, tests, and native helpers.
   - Prefer resource overlays and product config over forking AOSP framework code.

2. **x86_64 device/product configuration**
   - New product: `device/daymate/daymate_x86_64/`.
   - Files: `AndroidProducts.mk`, `daymate_x86_64.mk`, `BoardConfig.mk`, `device.mk`, overlays, `fstab.*`, `init.daymate.rc`.
   - Inherit from Cuttlefish x86_64 or generic x86_64 base first, then specialize.
   - `TARGET_ARCH=x86_64`, x86_64 ABI, GKI kernel, dynamic partitions, A/B slots for release.

3. **Soong and Android.bp modules**
   - `daymate_core_lib`: Kotlin/JVM logic from canonical core.
   - `DaymateCoreService`: privileged system service.
   - `DaymateVoice`: system app with recognition/TTS/voice interaction services.
   - `DaymateLauncher`: Launcher3 derivative or overlay-driven launcher.
   - `DaymateSettingsOverlays`: resource overlays for Settings/SystemUI.
   - `DaymateInstaller`: recovery/system installer UI.
   - Host tests remain Python/Kotlin; Android instrumentation tests added as `android_test`.

4. **Framework integration, services, AIDL/Binder**
   - AIDL: `com.daymate.IDaymateCore`, `com.daymate.IDaymateConfirmation`, `com.daymate.IDaymateVoiceSession`.
   - Manager class exposed to system apps.
   - Service registered in `SystemServer` with a stable service name.
   - Binder interface restricted by SELinux and signature permission.
   - Handlers execute only after receipt/safety validation from canonical core.

5. **SystemUI and launcher**
   - SystemUI: taskbar, voice indicator, microphone privacy dot, confirmation dialog, quick tiles.
   - Launcher: Launcher3-based desktop with app drawer, keyboard navigation, recent apps, windows/task groups.
   - Use resource overlays for branding/theme; avoid deep framework forks unless behavior cannot be overlaid.

6. **Settings and accessibility**
   - DAYMATE voice/privacy/accessibility screens integrated into AOSP Settings.
   - Accessibility via real `AccessibilityService`, `AccessibilityManager`, `AccessibilityNodeInfo`.
   - Permissions: `BIND_ACCESSIBILITY_SERVICE`, signature-only settings writes, user-controlled switch access/screen reader/talkback coexistence.

7. **Audio and microphone services**
   - Capture via `AudioRecord` with `VOICE_RECOGNITION` source; output via `AudioTrack`/`AAudio`.
   - Audio HAL for x86_64 PC: ALSA-based generic/USB audio; no direct raw device access from apps.
   - Audio focus, foreground service types, notification/privacy indicator required.

8. **Offline voice recognition and TTS**
   - ASR: `RecognitionService` implementation with approved local engine/model.
   - TTS: `TextToSpeech.Engine` implementation with approved local voices.
   - Voice interaction: `VoiceInteractionService` for assistant lifecycle.
   - No network fallback by default; airplane-mode acceptance test mandatory.
   - Engine/model selection requires approval and license review.

9. **Local wake-word detection**
   - Preferred: Sound Trigger HAL/`AlwaysOnHotwordDetector` when hardware supports it.
   - Fallback: software detector in a foreground service.
   - Push-to-talk remains the first activation path; wake word is opt-in.
   - Must show visible microphone state and obey retention/privacy policy.

10. **Bootloader, kernel and init**
    - x86_64 boot chain: EFI/BOOT + GRUB/ISOLINUX or EFISTUB loading AOSP GKI kernel, ramdisk, and system images.
    - Kernel: `android16-6.12` GKI with vendor modules; avoid out-of-tree core changes where possible.
    - Init: AOSP `init.rc`, `init.daymate.rc`, `ueventd.rc`, `fstab.*`, properties.
    - Verified boot: AVB/dm-verity with release keys created only after approval.

11. **SELinux enforcing**
    - Domains: `daymatecore`, `daymatevoice`, `daymatelauncher`, `daymateinstaller`, `daymateupdate`.
    - Public/private/vendor sepolicy split; binder service contexts; file contexts for models, config, logs.
    - Start on `userdebug`, but release acceptance requires enforcing with zero unexpected denials.

12. **Installer, recovery and updates**
    - Use AOSP recovery and `update_engine`, not a custom bootloader rewrite.
    - A/B partitions where feasible; signed OTA packages; rollback protection.
    - Installer UI can reuse `installer/*` planning models but must call AOSP-sanctioned recovery/update APIs.

13. **Desktop/tablet/touch adaptation**
    - Use `WindowMetrics`/`WindowSizeClass` mapping to resource qualifiers and multi-window mode.
    - Large-screen taskbar, freeform/resizable activities, keyboard shortcuts, mouse pointer, touch gestures.
    - External display/DPI scaling via `WindowManager`/`DisplayManager` policy, not custom compositor replacement.

---

## 3. Build targets

### Target A — Baseline x86_64 Android for Cuttlefish

Purpose: prove the AOSP host, toolchain, and virtualization work before adding DAYMATE.

- Product: verify available targets after sync; typical candidates include `aosp_cf_x86_64_only_phone`, `aosp_cf_x86_64_pc`, or `aosp_cf_x86_64_phone`.
- Variant: `userdebug` for development.
- Release config: determine from the Android 16 tree (`trunk_staging` on that generation; do not assume newer `aosp_current`).
- Commands will be run only after approval: `lunch`, `m`, `launch_cvd`, `adb shell`.
- Evidence: boot completed, `adb shell getprop` values match Android 16/x86_64, no critical SELinux denials, screenshot/WebRTC view, `cvd status` healthy.

### Target B — Custom DAYMATE x86_64 PC OS

Purpose: real DAYMATE product with system apps, services, voice, launcher, security policy, installer, and release artifacts.

- Product: `daymate_x86_64`, inheriting Target A baseline.
- Adds:
  - DAYMATE core service and AIDL.
  - DAYMATE launcher/SystemUI overlays.
  - Voice apps/services and approved engines/models.
  - SELinux domains and file contexts.
  - Installer/recovery/update policy.
  - Product overlays and build/ISO scripts.
- Variants: `eng`/`userdebug` during development; `user` only for release candidate.
- Produces: OTA packages, signed images, boot/kernel/ramdisk/vendor/system images, then bootable ISO.

### Dependency progression

`approved Linux host -> AOSP sync -> Target A build -> Cuttlefish boot -> Target B product -> Cuttlefish DAYMATE boot -> real voice -> security/accessibility -> PC hardware -> installer/recovery -> ISO -> release validation`

Target B must not begin before Target A boots reliably; otherwise failures cannot be attributed cleanly.

---

## 4. Hardware and build-host requirements

Build machine must be separate from the eventual DAYMATE target PC.

### Minimum official AOSP host requirements

- 64-bit x86_64 host.
- At least **400 GB free disk**: roughly 250 GB checkout + 150 GB build.
- At least **64 GB RAM**; Google uses 72-core/64 GB machines and reports about 40 minutes for a full build there.
- 64-bit Linux with glibc 2.17 or later.
- Ubuntu 18.04+ supported by current AOSP docs; Ubuntu 22.04 LTS or 24.04 LTS preferred for a stable FOSS environment.
- OpenJDK, Make, Python 3, Repo 2.4+; AOSP includes prebuilt JDK/Make/Python for current branches.
- Typical Ubuntu packages: `git-core gnupg flex bison build-essential zip curl zlib1g-dev libc6-dev-i386 x11proto-core-dev libx11-dev lib32z1-dev libgl1-mesa-dev libxml2-utils xsltproc unzip fontconfig`.

### CPU/storage recommendation

- 16+ physical cores strongly recommended; 6 cores with 64 GB RAM can take roughly six hours for a full build.
- Fast NVMe SSD; 1 TB free is safer if multiple products, Cuttlefish images, and OTA artifacts are retained.
- Avoid network filesystems for `out/`.

### Cuttlefish virtualization requirements

- Hardware virtualization available: `vmx` or `svm`; `/dev/kvm` must exist on x86.
- User added to `kvm`, `cvdnetwork`, and `render` groups where applicable.
- Cuttlefish host packages/build scripts from `device/google/cuttlefish` or `android-cuttlefish`.
- `launch_cvd`, `stop_cvd`, `adb`, `fastboot`, WebRTC viewer at `https://localhost:8443`.
- No Hyper-V/VirtualBox/WSL changes may be made without explicit approval.

### Prefer free/open-source stack

- Ubuntu LTS, AOSP, Repo, Git, Clang/LLVM prebuilts from AOSP, Linux GKI kernel, Cuttlefish.
- Avoid macOS and Windows for building; they are not supported AOSP build hosts.

---

## 5. Migration table

| Existing module | Future Android location | Integration method | Key dependencies | Priority | Acceptance tests |
|---|---|---|---|---|---|
| `daymate/core` Kotlin | `frameworks/base/services/.../daymate/` or privileged app | Adapt; canonical runtime core behind AIDL | Voice bridge, handlers, config | P0 | Core runner 39/0; AIDL positive/negative; forged/reused receipt rejected |
| `daymate/core` Rust | `vendor/daymate/native/` optional | Rewrite/JNI later; not first wave | Rust toolchain, JNI/AIDL | P2 | Native selftest 21/0; parity tests before enabling |
| `core-kotlin` | none / reference archive | Freeze reference-only | none | P3 | Confirm no product module imports `com.daymate.reference.core` |
| `voice/pipeline` | `packages/apps/DaymateVoice` | Adapt | ASR, context, NLU, safety, planner | P0 | Fixture tests + Android offline end-to-end |
| `voice/context` | `packages/apps/DaymateVoice` session manager | Adapt | PTT input, hotword detector | P0 | Wake-off default; PTT allowed; retention denied |
| `voice/audio` | `packages/apps/DaymateVoice/audio` | Adapt to `AudioRecord`/`AAudio` | Audio HAL | P1 | Mic permission denied path; audio focus; privacy indicator |
| `voice/asr` | `RecognitionService` in DaymateVoice | Interface reuse; real engine adapter | Approved offline ASR model | P1 | Airplane-mode transcript; unavailable engine fail-closed |
| `voice/tts` | `TextToSpeech.Engine` in DaymateVoice | Interface reuse; real engine adapter | Approved TTS voices | P1 | Offline spoken response; unavailable returns explicit result |
| `voice/vad` | DaymateVoice front end | Adapt/fallback | audio | P1 | Synthetic loud/quiet frames; no false transcript |
| `voice/wakeword` | Sound Trigger or foreground service | Interface reuse; real detector required | HAL/model, opt-in setting | P2 | Disabled by default; opt-in; visible indicator |
| `voice/language` | DaymateVoice language router | Direct reuse/fallback | pipeline | P0 | en/hi/hinglish fixtures; unknown rejected |
| `voice/nlu` | DaymateVoice local intent parser | Direct reuse for fixed intents | language, safety, planner | P0 | English/Hindi/Hinglish fixtures; unsafe command rejected |
| `voice/planner` | DaymateVoice planner | Direct reuse; extend allow-list carefully | NLU, bridge | P0 | Only closed action plans; settings control unplanned |
| `voice/safety` | DaymateVoice + core double gate | Direct reuse + Android checks | NLU, core | P0 | Shell tokens rejected; low confidence rejected |
| `voice/action_engine` | system service executor | Adapt receipt authority | canonical core | P1 | Forged/expired/reused receipts rejected |
| `voice/integration` | `IDaymateCore` client bridge | Adapt in-process calls to Binder | core, voice planner | P0 | Voice turn reaches core; receipt issued; confirmation hand-off |
| `apps/assistant` | `packages/apps/DaymateAssistant` | Adapt domain model to UI/service | voice, core | P1 | Conversation persistence; offline operation |
| `apps/notes` | `packages/apps/DaymateNotes` | Adapt to Room/ContentProvider | core handlers | P1 | Create/read via voice and UI; no payload leakage logs |
| `apps/tasks` | `packages/apps/DaymateTasks` | Adapt to Room/reminders | core handlers | P1 | Reminder confirmation; duplicate dispatch rejected |
| `apps/files` | `packages/apps/DaymateFiles` | Adapt to scoped storage | permission model | P2 | Unauthorized path denied; SAF path allowed |
| `apps/browser` | policy for default browser | Adapt; INTERNET approval required | network policy | P2 | Offline default; explicit network consent |
| `apps/settings` | AOSP Settings overlay/screens | Adapt via intents/overlays | signature settings | P1 | navigate_settings only; mutation rejected |
| `apps/launcher` | Launcher3 derivative | Adapt app drawer/recent/keyboard model | launcher role | P1 | Default home; keyboard nav; recent apps |
| `apps/app_store` | local/offline app repo | Adapt with install consent | package installer | P2 | Signature/user consent; unsigned package rejected |
| `apps/calculator`, `clock`, `calendar`, `media` | respective Android apps | Direct domain reuse + UI adapters | calendar/media permissions | P2 | Model tests + Android permission denial tests |
| `apps/accessibility_tools` | accessibility app/service | Adapt to `AccessibilityService` | BIND_ACCESSIBILITY_SERVICE | P2 | Service bind; node safety; no unsafe actions |
| `daymate/accessibility` | Settings.Secure/DeviceConfig adapter | Adapt preference store | accessibility framework | P2 | Settings persist; unsafe changes require signature |
| `daymate/design` | resources/Compose theme | Direct reuse/generate resources | UI apps | P1 | Contrast checks; theme switching |
| `daymate/launcher`, `daymate/shell` | Launcher3/SystemUI | Adapt layout policies | WindowManager | P1 | Large-screen layout; taskbar; keyboard/mouse |
| `daymate/systemui` | SystemUI overlay/plugin | Adapt confirmation bridge | trusted UI, core | P0 | Touch/system confirmation works; voice confirmation rejected |
| `daymate/notifications`, `quicksettings`, `lockscreen` | SystemUI/keyguard | Adapt policy models | NotificationManager | P2 | Channel behavior; tiles; keyguard boundary |
| `daymate/services` | SystemServer/AIDL registry | Rewrite to real services | Binder, SELinux | P0 | `service list`; SELinux enforcing; no unregistered calls |
| `daymate/settings` | DeviceConfig/SharedPreferences | Adapt | Settings app | P1 | Local-only default; persistence; reset path |
| `graphics/` + submodules | WindowManager/SystemUI/Launcher | Adapt policies; rewrite rendering specifics | WindowManager/SurfaceFlinger | P2 | Window-size classes; DPI; external display; frame budget |
| `device/configuration`, `product`, `sepolicy` | `device/daymate/daymate_x86_64/` | Rewrite into `.mk`, `.bp`, `.te` | AOSP build system | P0 | Product builds; sepolicy compiles; `lunch` appears |
| `boot/*`, `kernel/configuration` | `device/daymate/...`, kernel fragments | Rewrite to init/fstab/cmdline/GKI config | GKI kernel, AVB | P1 | Correct cmdline; mount all partitions; no write to reference ISO |
| `build/*` | host release tooling | Rewrite as trusted host scripts | AOSP build outputs | P2 | Gate evaluator passes only with real evidence |
| `installer/*` | recovery/installer app | Rewrite to AOSP recovery/update APIs | update_engine, signed OTA | P2 | Fresh install; A/B update; rollback; failed install recovery |
| `recovery` | `bootable/recovery` integration | Rewrite policy to recovery UI | recovery, keys | P2 | Recovery reachable; signed package only |
| `security/*` | framework/sepolicy/package verifier | Rewrite into real Android enforcement | keystore, AVB, SELinux | P1 | Signature checks; no sensitive payload logs; enforcing clean |
| `tests/*` | host + Android instrumentation | Keep host tests; add `android_test` | all modules | P0 | Existing 96/138/39/31/21 checks remain green |
| `tools/*.py` | host verification | Keep as offline tooling | cached Kotlin/Rust | P0 | `verify_all.py` still exits 0 |

---

## 6. Development phases

### Phase 0 — Planning and approval gates

- **Status:** current phase.
- **Completion criteria:** roadmap accepted; explicit approvals recorded for each high-risk operation.
- **Evidence:** approval record; no sync/build/system changes yet.

### Phase 1 — AOSP baseline build

- **Dependencies:** approved Linux host, network approval, disk allocation.
- **Work:** sync frozen `android-16.0.0_r4`; build Target A.
- **Completion criteria:** `m` completes for baseline x86_64 Cuttlefish target with zero build errors.
- **Evidence:** manifest revision, `lunch` output, build log, image list in `out/`.

### Phase 2 — Cuttlefish boot

- **Dependencies:** Phase 1, KVM, host packages.
- **Work:** `launch_cvd`; validate baseline Android.
- **Completion criteria:** boot completes; `adb shell` works; `getprop` confirms Android 16/x86_64; no blocking SELinux denials.
- **Evidence:** `cvd status`, `adb shell getprop`, screenshot/logcat, boot time.

### Phase 3 — DAYMATE Android product

- **Dependencies:** Phase 2.
- **Work:** create `device/daymate/daymate_x86_64`, AIDL service, Soong modules, canonical core wiring, sepolicy skeleton.
- **Completion criteria:** Target B builds; DAYMATE service appears in `service list`; host core tests still pass.
- **Evidence:** product build log, image manifest, service list, sepolicy compile output.

### Phase 4 — SystemUI and launcher

- **Dependencies:** Phase 3.
- **Work:** DaymateLauncher, taskbar, confirmation UI, quick settings, overlays.
- **Completion criteria:** default home works; touch/keyboard/mouse navigation; confirmation dialog works from touch/system only.
- **Evidence:** screenshots/video, UI instrumentation tests, voice-confirmation-denied log.

### Phase 5 — Real voice services

- **Dependencies:** approved engines/models; Phase 3 service boundary.
- **Work:** offline ASR/TTS adapters, audio capture, PTT, optional wake word.
- **Completion criteria:** end-to-end voice command works offline through real audio path; unavailable engine fails closed.
- **Evidence:** airplane-mode test, audio permission denial test, latency measurements, privacy-indicator verification.

### Phase 6 — Accessibility and security integration

- **Dependencies:** Phases 3–5.
- **Work:** accessibility services, signature permissions, SELinux domains/contexts, keystore-backed config, redacted audit.
- **Completion criteria:** enforcing SELinux with no unexpected denials; accessibility flows usable; no payload/token leakage in logs.
- **Evidence:** `getenforce`, `dmesg`/logcat audit review, permission matrix, privacy tests.

### Phase 7 — PC hardware support

- **Dependencies:** stable Cuttlefish product.
- **Work:** x86 PC audio, graphics, Wi-Fi/Ethernet, USB, input, suspend/resume, multi-monitor.
- **Completion criteria:** target PC boots from test image and core peripherals work.
- **Evidence:** hardware matrix, `dmesg`, `lspci`/`lsusb`, functional test results.

### Phase 8 — Installer and recovery

- **Dependencies:** Phase 7, signing approval.
- **Work:** A/B partitions, recovery UI, signed OTA, rollback policy.
- **Completion criteria:** fresh install, successful update, failed-update rollback, signed-package enforcement.
- **Evidence:** OTA logs, slot metadata, rollback screenshots, signature verification.

### Phase 9 — Bootable ISO

- **Dependencies:** Phases 1–8, ISO build approval, release keys if release-signed.
- **Work:** EFI/BIOS boot assets, kernel/ramdisk/system images, ISO packaging.
- **Completion criteria:** ISO boots on UEFI and legacy BIOS test machines; reference ISO remains untouched.
- **Evidence:** SHA-256 of new ISO, boot logs, install logs, diff proving reference ISO unchanged.

### Phase 10 — Final hardware validation and release

- **Dependencies:** all prior phases.
- **Work:** CTS/VTS where applicable, performance, privacy, accessibility, security review, release checklist.
- **Completion criteria:** all release gates pass; no known critical/privacy regressions; release signing approved.
- **Evidence:** CTS/VTS reports, hardware matrix, signed build manifest, final audit report.

---

## 7. Blockers and approvals

No prior approval is assumed. Each of these requires explicit approval before action:

1. AOSP `repo init`/`repo sync` and all network downloads.
2. Repo launcher installation or verification key setup.
3. Apt/system package installation on the build host.
4. Disk allocation, partition creation, formatting, mounting, or `OUT_DIR` relocation.
5. Any WSL, Hyper-V, VirtualBox, KVM, user-group, or BIOS/UEFI virtualization change.
6. Cuttlefish `launch_cvd`/`stop_cvd` and VM state changes.
7. Downloading or selecting offline ASR/TTS/wake-word engines and models, including license acceptance.
8. Gradle plugin/dependency downloads.
9. Creating signing keys, AVB/vbmeta keys, OTA keys, certificates, or keystores.
10. Signing builds, OTAs, or ISOs.
11. Writing installers or images to physical disks or removable media.
12. Installing DAYMATE OS on a target PC.
13. Publishing repositories, releases, logs, or artifacts.
14. Git commits, tags, pushes, or remote operations.

---

## Final output

### Single next milestone

**Approve and provision a dedicated Linux x86_64 AOSP build host, then sync the frozen `android-16.0.0_r4` manifest and build the baseline Cuttlefish x86_64 target.** No DAYMATE code changes are the critical path; the build environment is.

### What you need to arrange manually

- Written approval for AOSP download/sync and disk usage.
- A separate build machine: 64-bit Linux, >=64 GB RAM, >=400 GB free (preferably 1 TB NVMe), hardware virtualization/KVM.
- Ubuntu 22.04/24.04 LTS or equivalent glibc-based distro.
- Required packages and Repo installation authority.
- Approval/selection for offline voice engines and models.
- Approval for any signing keys and later release signing.
- A target PC for eventual hardware validation, kept separate from the build machine.

### What OpenCode can implement safely without a build machine

- Write and refine architecture/product documentation.
- Prepare proposed `Android.bp`, `.mk`, AIDL, `init.rc`, sepolicy, and overlay drafts as reviewable text.
- Port/structure Kotlin modules into proposed Android package layouts without building them.
- Add host-side tests, static checks, and migration checklists.
- Map every existing module to an Android integration point.
- Audit code for unsafe direct reuse, duplicate cores, and missing adapters.
- Prepare approval request checklists and evidence templates.

### What cannot proceed until a suitable Linux build environment is available

- AOSP sync and branch verification.
- Soong builds, `lunch`, `m`, and product image generation.
- Cuttlefish boot and `adb` validation.
- AIDL/Binder service registration inside a real Android build.
- SELinux policy compilation and enforcing validation.
- APK/system-app signing and installation.
- Kernel/init/AVB/dm-verity integration.
- OTA generation, installer testing, bootable ISO creation, CTS/VTS, and final hardware release validation.

**Implementation must not start until the required approvals and Linux build environment are in place.**

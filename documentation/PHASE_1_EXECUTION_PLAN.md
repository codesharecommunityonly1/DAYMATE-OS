# DAYMATE OS — Phase 1 Final Technical Execution Plan

**Phase:** Phase 1 planning only — implementation has NOT started  
**Date:** 2026-11-27  
**Status:** Research, review and planning only. No source sync, no build, no install, no VM creation, no ISO modification, no system configuration change, no credentials.  
**Target result of the full programme:** a genuine, bootable, x86_64 PC ISO of an Android 16 AOSP (API 36) based operating system named DAYMATE OS.

---

## 1. Plain-language summary

DAYMATE OS will be a complete Android operating system for ordinary PCs, not an app and not a launcher. To get there safely we use **two separate targets**:

1. **A development target** — an official Android 16 x86_64 virtual device (Cuttlefish). This is where we prove the Android 16 source builds and behaves correctly. It is a test device, not the final product.
2. **A shipping target** — a new DAYMATE x86_64 PC product that adds a PC kernel, bootloader, installer and ISO. This is the real operating system that can be installed on another computer.

Phase 1 does **not** start with buying hardware, downloading Android, or building. It starts with your approval of this plan. After approval, the first practical work is to prepare a capable Linux build machine, sync the exact Android 16 tag, build the unmodified development target, boot it, and measure it. Only then do we begin the PC boot/ISO work.

The original development environment was a planning and light-testing machine. Its specifications are intentionally omitted from this public document; those limits do **not** define the final hardware target and are **not** a reason to abandon the project.

---

## 2. TASK 1 — Review of the eleven Phase 0 reports

All seven Phase 0 reports were re-read in full, plus the four older background reports. The seven Phase 0 reports are preserved unchanged. The four older reports are historical background only.

### 2.1 Report inventory and role

| # | File | Role | Current status |
|---|---|---|---|
| 1 | `DAYMATE_ARCHITECTURE.md` | Logical OS architecture and safety model | Valid as a design proposal; not an execution authorization |
| 2 | `ANDROID16_SOURCE_ANALYSIS.md` | Android 16 tag, manifest, x86_64 products, kernel family | Valid, with one path correction (C2) |
| 3 | `X86_64_FEASIBILITY.md` | PC boot, kernel, hardware and ISO feasibility | Valid; resource estimates superseded by official data (C3) |
| 4 | `VOICE_ENGINE_EVALUATION.md` | Offline voice candidate evaluation | Valid; no engine finally selected, as stated |
| 5 | `PERFORMANCE_STRATEGY.md` | Measurement process and relative gates | Valid process; absolute provisional budgets added in this plan (C7) |
| 6 | `DEVELOPMENT_ROADMAP.md` | Phase gates 0–8 | Valid; Phase 1 detailed below |
| 7 | `DEPENDENCY_AND_LICENSE_REPORT.md` | Dependency, license and approval constraints | Valid; JDK assumption in older report corrected (C2) |
| 8 | `01_iso_analysis.md` | Android 9 reference ISO inspection | Valid background; reference only |
| 9 | `02_compatibility_findings.md` | Static environment compatibility assessment | Valid background; no boot test was performed |
| 10 | `03_missing_dependencies.md` | Environment gaps at the time of the first inspection | Superseded where it refers to Android 9 tooling (C1, C2) |
| 11 | `04_architecture_and_roadmap.md` | Early Android 9/Android 11 proposal | Superseded by the seven Phase 0 reports (C1) |

### 2.2 Inconsistencies, unsupported claims and assumptions corrected

| ID | Finding in older material | Correction applied in this plan |
|---|---|---|
| C1 | `04_architecture_and_roadmap.md` recommends Android 11 `r-x86` or staying on Android 9, and `03_missing_dependencies.md` asks approval for an Android 9 base. | Those are historical. The confirmed requirement is Android 16 AOSP, API 36. They are not execution options. |
| C2 | `03_missing_dependencies.md` says OpenJDK 8 is needed for the platform build. | That was correct for the Android 9 reference, not for Android 16. The verified `android-16.0.0_r4` manifest contains `prebuilts/jdk/jdk21` and `prebuilts/jdk/jdk25`; official guidance says the release branch ships prebuilt OpenJDK, Make and Python 3. Use the tag's prebuilt toolchain; confirm the exact JDK from the synced tree. Do not install OpenJDK 8. |
| C3 | Phase 0 estimated 70–120 GB storage and 16 GB minimum RAM for a full AOSP build. | Current official AOSP requirements state **at least 400 GB free disk (≈250 GB checkout + 150 GB build)** and **a minimum of 64 GB RAM**. These are used as conservative build-host sizing. Smaller shallow/partial checkouts may reduce this, but are an optimization, not the baseline assumption. |
| C4 | An x86_64 target name can be mistaken for a PC OS target. | Verified at the tag: `aosp_cf_x86_64_pc` exists but is a **Cuttlefish virtual device with a PC form factor**, not an installable PC ISO. `aosp_x86_64` is a generic AOSP x86_64 product. Neither is DAYMATE's shipping target. |
| C5 | Product makefile location was described generically. | Verified exact location at the tag: `platform/build/+/android-16.0.0_r4/target/product/AndroidProducts.mk` inside the `platform/build` repository. |
| C6 | Android-x86 is the closest PC ISO reference. | True, but its documented branches still stop at Android 11 (`r-x86`). Its instructions also say to add `androidboot.selinux=permissive` since Nougat. That must **not** be copied into DAYMATE: SELinux stays enforcing. Android-x86 is a reference for structure and tooling, not a drop-in Android 16 base. |
| C7 | `PERFORMANCE_STRATEGY.md` defines only relative gates after a baseline. | Correct process, but the user asked for absolute measurable budgets. Section 7 of this plan adds explicit **provisional, unverified** targets. They do not become facts until measured. |
| C8 | No performance or boot evidence exists. | Confirmed. This plan makes no performance, accuracy, boot-time or ISO claim. |
| C9 | Development-environment limitations could be read as the product hardware target. | Rejected. Build-host sizing and final-device performance budgets are defined independently of the original development environment. |
| C10 | Wispr Flow might be treated as an offline ASR engine. | Not accepted. Wispr Flow is development dictation only, never an embedded DAYMATE speech engine, and no configuration was changed. |
| C11 | GMS availability could be assumed. | AOSP does not include Google Mobile Services. DAYMATE must work without GMS; adding proprietary Google components needs separate approval. |
| C12 | Security patch level could be treated as permanent. | The selected tag has SPL `2025-12-05`. A later security update requires an explicit, documented tag change, never a silent substitution. |

---

## 3. TASK 2 — Finalised Android foundation

### 3.1 Verified facts

| Item | Verified value | Evidence |
|---|---|---|
| Platform | Android 16 | Official build-number table |
| API level | **36** | Official build-number table: Android16 = API 36; Android16 QPR2 = 36.1; Android17 = 37 |
| Exact stable tag | **`android-16.0.0_r4`** | Official build-number table |
| Build ID | **`BP4A.251205.006`** | Official build-number table |
| Security patch level | **`2025-12-05`** | Official build-number table |
| Manifest default revision | **`refs/tags/android-16.0.0_r4`** | Decoded `platform/manifest/+/refs/tags/android-16.0.0_r4/default.xml` |
| Manifest superproject revision | **`android-16.0.0_r4`** | Same decoded manifest |
| Manifest remote | `aosp`, `sync-j="4"` | Same decoded manifest |
| Kernel family | **`android16-6.12`** | Official GKI release documentation; x86_64 GKI build guidance |
| Build flow | `source build/envsetup.sh` → `lunch <target>` → `m` | Official AOSP building documentation |
| Output | `$OUT_DIR`, otherwise `out/target/product/<target>/` | Official AOSP building documentation |
| Prebuilt toolchain | Manifest contains `prebuilts/jdk/jdk21`, `prebuilts/jdk/jdk25`, `prebuilts/clang/host/linux-x86`, `kernel/prebuilts/6.12/x86_64` | Decoded tag manifest |
| Build host requirements (current official guidance) | 64-bit Linux with glibc ≥ 2.17; Ubuntu ≥ 18.04 for Android 11+; ≥400 GB disk; ≥64 GB RAM; repo ≥ 2.4 | Official AOSP requirements page |
| Licensing | Apache 2.0 is the preferred AOSP license and covers most Android software; exceptions exist; Linux kernel patches are GPLv2 with system exceptions | Official AOSP licensing guidance |

### 3.2 x86_64 product evidence at the exact tag

Verified from `platform/build/+/android-16.0.0_r4/target/product/AndroidProducts.mk`:

```text
aosp_x86_64.mk
aosp_64bitonly_x86_64.mk
generic_system_x86_64.mk
mainline_system_x86_64.mk
module_x86_64.mk
module_x86_64only.mk
COMMON_LUNCH_CHOICES includes aosp_x86_64-trunk_staging-eng
```

Verified from `device/google/cuttlefish/+/android-16.0.0_r4/AndroidProducts.mk`:

```text
aosp_cf_x86_64_phone
aosp_cf_x86_64_pc
aosp_cf_x86_64_only_phone
aosp_cf_x86_64_foldable
aosp_cf_x86_64_auto
aosp_cf_x86_64_tv
COMMON_LUNCH_CHOICES includes aosp_cf_x86_64_phone-trunk_staging-userdebug
                          aosp_cf_x86_64_pc-trunk_staging-userdebug
```

The exact lunch string must be confirmed from the `lunch` menu of the synced tag. The official documentation's `aosp_current` example belongs to a development release configuration and must not be assumed to exist unchanged on this stable tag.

### 3.3 Recommended exact foundation

```text
AOSP tag:          android-16.0.0_r4
Manifest URL:      https://android.googlesource.com/platform/manifest
Manifest revision: refs/tags/android-16.0.0_r4
API level:         36
Build ID:          BP4A.251205.006
Security patch:    2025-12-05
Kernel family:     android16-6.12
Validation target: Cuttlefish x86_64 (primary), generic x86_64/GSI (secondary)
Shipping target:   custom DAYMATE x86_64 PC product (created later)
```

**Decision rule:** do not silently change Android 16 to Android 16 QPR2 (API 36.1), Android 17 (API 37), Android 11 Android-x86, or Android 9. Any change requires a new explicit decision.

---

## 4. TASK 3 — Finalised two-target strategy

### 4.1 Target A — framework development and validation (build this first)

**Purpose:** prove the Android 16 source builds and runs correctly before adding PC-specific code.

| Item | Choice |
|---|---|
| Primary target | Cuttlefish x86_64, for example `aosp_cf_x86_64_phone-trunk_staging-userdebug` or `aosp_cf_x86_64_pc-trunk_staging-userdebug`; exact name confirmed from the synced tag |
| Secondary target | `aosp_x86_64` generic product and/or `generic_system_x86_64` / `mainline_system_x86_64` GSI for app and framework compatibility checks |
| Host | Linux x86_64 with KVM; preferably the approved dedicated build host |
| Output | Cuttlefish virtual device images / generic system images |
| What it proves | Build reproducibility, API 36 framework behavior, system services, ADB, app compatibility, baseline performance, graphics/input/audio on virtual hardware |
| What it does NOT prove | Physical PC boot, UEFI/BIOS installer, real PC driver coverage, ISO generation |

Cuttlefish is the canonical high-fidelity virtual device for current AOSP framework work. An emulator or Cuttlefish image must never be presented as the DAYMATE OS PC operating system.

### 4.2 Target B — DAYMATE x86_64 PC operating system (build after Target A passes)

**Purpose:** produce the actual installable OS.

Working name: `daymate_x86_64`.

New components required:

| Area | Required work |
|---|---|
| Product/device config | `device/daymate/x86_64/`, `AndroidProducts.mk`, product makefiles, overlays, default apps, permissions |
| Kernel | `android16-6.12` x86_64 GKI baseline plus defconfig fragments and modules for storage, USB, PCI, input, graphics, audio, networking, firmware loading and power management |
| Boot chain | kernel `bzImage` with EFI stub, initramfs, Android ramdisk, `fstab`, boot parameters, recovery mode |
| Bootloaders | GRUB2/UEFI (`BOOTx64.EFI`) and ISOLINUX/SYSLINUX for legacy BIOS |
| ISO | hybrid ISO structure, El Torito EFI entry, SquashFS or equivalent compressed system payload, `isohybrid` treatment, checksum files |
| Installer | live session, install-to-disk, separate `/data`, recovery and rollback path, safe handling of existing OS installations |
| Hardware enablement | graphics/DRM fallback, audio HAL, keyboard/mouse/touch input, Wi-Fi/Ethernet firmware |
| Security | SELinux policy for DAYMATE services, no permissive boot hack, permissions model, update verification design |
| DAYMATE integration | shell, settings, voice stack, deterministic action engine, models, accessibility, privacy controls |

### 4.3 What can be reused from Target A

Reused without redesign:

- ART, Binder, package manager, activity/window management, input and audio framework;
- SurfaceFlinger and the standard Android graphics stack;
- permission model, keystore basics, SELinux framework;
- Mainline/APEX modules where compatible with the x86_64 product;
- system apps and resources inherited from the AOSP product;
- build system (`source`, `lunch`, `m`), Cuttlefish-derived test evidence;
- `android16-6.12` GKI configuration as the kernel starting point.

### 4.4 PC boot chain

```text
PC firmware (UEFI or legacy BIOS)
   |
   +-- UEFI: GRUB2 BOOTx64.EFI / grubx64.efi + grub.cfg
   +-- BIOS: ISOLINUX/SYSLINUX menu
   |
   v
Linux x86_64 bzImage + initramfs
   |
   v
Android init + fstab + SELinux enforcing
   |
   v
Mount system/vendor, start Zygote and system server
   |
   v
SurfaceFlinger + HALs + input/audio
   |
   v
DAYMATE shell, voice service, action engine
```

**UEFI/GRUB integration approach:**

1. Build or obtain GRUB2 EFI binaries as an approved build dependency.
2. Place `BOOTx64.EFI`, `grubx64.efi`, `grub.cfg`, kernel and initramfs in the ISO layout.
3. Register the EFI image in the ISO El Torito boot catalog.
4. Provide ISOLINUX configuration for BIOS systems.
5. Make the ISO hybrid so the same image can be written to USB.
6. Test both paths in a VM before any physical machine.
7. Keep Secure Boot disabled during development. Any signing is a later, separately approved step.

**Verified boot note:** Android Verified Boot on a PC installer path is not the same as on a phone with a locked bootloader. Do not claim verified boot until a PC-specific integrity design is implemented and tested.

### 4.5 ISO and installer generation (conceptual, not yet executed)

```text
built Android 16 system/vendor images
   + android16-6.12 x86_64 kernel + initramfs
   + DAYMATE product apps, resources and models
   + GRUB2/UEFI + ISOLINUX/BIOS assets
   + installer scripts and recovery assets
        |
        v
assemble ISO tree -> compress payload -> create bootable ISO -> make hybrid
        |
        v
SHA-256 + build manifest + test report
```

Exact tools (for example `xorriso`/`mkisofs`, `mtools`, `squashfs-tools`, `syslinux-utils`) require approval before installation or use. The existing Android 9 ISO remains untouched and is only a reference for understanding structure.

---

## 5. TASK 4 — Finalised build strategy

### 5.1 Options compared

| Option | Advantages | Disadvantages / risks | Verdict |
|---|---|---|---|
| **Separate dedicated Linux build machine** (local, owned/controlled) | Full control, reproducible, offline-capable, no recurring cloud cost, easiest for repeat builds | Requires suitable hardware and initial setup cost/availability | **Recommended if available** |
| **Remote Linux build host** (approved cloud or private server) | Fastest to provision, can be powerful, output can be transferred to project storage | Data leaves local environment; needs SSH/credentials; recurring cost; transfer of large artifacts; trust and cleanup requirements | **Recommended alternative** if no local machine is available |
| **Local coordination host (for example WSL2)** | No new hardware; useful for documentation, light analysis and small tests | Resource-limited and may have host virtualization interactions; official guidance asks ≥64 GB RAM and ≥400 GB disk; full build likely slow or unreliable | **Not suitable as the primary build host**; acceptable only for light coordination/tests after approval |
| **CI runners / shared community build servers** | No local hardware | Resource limits, untrusted environment, third-party policies, secret handling, poor reproducibility guarantees | Not recommended for release builds |
| **Container-only build on an inadequate host** | Clean dependency boundary | Containers do not create RAM, CPU or disk space | Not a solution by itself |

### 5.2 Recommended approach

Use an approved Linux build host with, at minimum:

- 64-bit Linux with glibc ≥ 2.17 (Ubuntu 22.04/24.04 class is preferred);
- **≥64 GB RAM** (more is better; 32 GB is below current official guidance);
- **≥400 GB fast SSD** free for checkout plus build output;
- ideally 8 or more physical cores, 16+ preferred;
- KVM if Cuttlefish will run on the same host;
- a separate `OUT_DIR` on fast storage.

Planning estimates only:

| Item | Planning estimate |
|---|---:|
| AOSP source checkout | ~250 GB official checkout guidance |
| Build output | ~150 GB official build guidance |
| ccache (optional) | 20–50 GB |
| Kernel source/build | 5–15 GB |
| Test VMs | 32–64 GB each |
| Voice models, initial payload | <0.5 GB target |
| Final hybrid ISO | target ≤2 GB |

Published AOSP build times vary widely with machine class, storage, build variant, cache state and whether the checkout is warm. No fixed build-time promise is made.

**Nothing is provisioned, purchased or provisioned remotely by this plan.** Development-environment limits are not used to reduce the product specification.

---

## 6. TASK 5 — Finalised offline voice stack

### 6.1 Comparison

All size/RAM/CPU figures below are published-typical or planning estimates. None is a DAYMATE measurement.

| Stage | Candidate | License | Languages | Model size / RAM (planning) | CPU profile | Offline | Fit |
|---|---|---|---|---|---|---|---|
| Wake word | openWakeWord | Apache 2.0 | Pretrained words mostly English; custom training possible | Small models; runtime TFLite/ONNX | Low, but must measure continuous idle cost | Yes | Shortlist; Android integration must be engineered |
| Wake word / KWS | sherpa-onnx KWS | Apache 2.0 engine | Model-dependent | Small | Low | Yes | Preferred shortlist |
| VAD | Silero VAD via sherpa-onnx | MIT (Silero), Apache 2.0 (sherpa-onnx) | Language-independent | Very small | Low | Yes | Preferred shortlist |
| ASR | Vosk small models | Engine Apache 2.0; per-model licenses | English US/IN, Hindi small models listed | ~36–42 MB model, ~300 MB runtime (published) | Moderate only during active recognition | Yes | Benchmark comparator |
| ASR / LID / VAD / TTS | sherpa-onnx | Apache 2.0 engine; per-model licenses | Many; Hindi/English to be verified per artifact | Model-dependent | Streaming supported; measure | Yes | Preferred unified runtime |
| Optional ASR | whisper.cpp | MIT engine; model license per artifact | Many | Larger, quantized variants | CPU-heavy | Yes | Optional benchmark only; not core path |
| TTS fallback | eSpeak NG | GPL-3.0 | 100+ languages incl. Hindi support to verify | Compact | Low | Yes | Small fallback if GPL accepted |
| TTS quality option | Piper (OHF-Voice) | GPL-3.0; voice licenses vary | Model-dependent | Moderate | Moderate | Yes | Later evaluation only |
| NLU | deterministic grammar/rules | Project-created | English/Hindi phrases as authored | Tiny | Very low | Yes | Core path |
| Optional NLU/LLM | compact local model | Model-dependent | Model-dependent | High | High | Yes | Optional, never always loaded |

### 6.2 Recommended minimal combination

```text
Activation:   push-to-talk first; local wake word second
Wake word:    sherpa-onnx KWS or openWakeWord — benchmark before selection
VAD:          Silero VAD (via sherpa-onnx) — benchmark before selection
ASR:          one primary runtime: sherpa-onnx streaming small model
              Vosk small English/Hindi kept only as a benchmark comparator
Language:     explicit locale selection first; spoken language ID only if needed
NLU:          deterministic grammar/rule engine with typed intents
TTS:          evaluate AOSP's bundled offline TTS first;
              eSpeak NG as compact fallback if GPL terms are accepted;
              Piper only as an optional later quality upgrade
Hinglish:     separate fixture-based evaluation; no support claim until measured
```

Rules:

- Use one speech runtime in the shipping product where possible; do not run two ASR engines at once.
- No large model is permanently loaded. Wake word is the only always-on listener and must be user-controllable with a visible microphone indicator.
- Common commands are handled deterministically. A model-based NLU or LLM is optional and never in the safety-critical path.
- The voice engine only produces a candidate intent with a confidence value. The action engine validates it against a typed allow-list, checks permissions, requests confirmation for consequential actions, asks for clarification on low confidence, and gives visible and spoken feedback.
- No arbitrary AI-generated shell commands, no silent message sending, no silent file deletion.
- Wispr Flow is not part of the offline speech stack.

### 6.3 Model lifecycle

```text
Boot:            no ASR model loaded except optional small wake word
Push-to-talk:    load/activate ASR -> recognize -> release or park per policy
Wake word:       lightweight detector only; activates full ASR on detection
TTS:             load voice on demand; release after idle timeout
Network:         disabled by default for core voice behavior
```

---

## 7. TASK 6 — Finalised performance requirements

**All numbers in this section are PROVISIONAL TARGETS, not verified results.** No baseline build exists, so none of these has been measured. They will be finalized after the unmodified Android 16 baseline boots and repeatable measurements exist. The reference environment for the targets is the approved Linux build/VM environment and later the intended PC class, **not** the original development environment.

| Metric | Provisional target | Measurement method | Status |
|---|---|---|---|
| Idle RAM | ≤2.0 GB total with wake word off; ≤2.3 GB with wake word on, after 10 minutes idle at shell-ready state | Perfetto + `dumpsys meminfo` PSS, 3 sessions | Provisional, unverified |
| Idle CPU | ≤3% average with wake word off; ≤5% with wake word on over 10 minutes at 1080p | Perfetto CPU trace + `dumpsys cpuinfo`; no sustained wake lock or runaway service | Provisional, unverified |
| Boot time | ≤45 s from power-on to DAYMATE shell ready on the reference SSD-backed VM; segment timings recorded | 5 runs after one warm-up; bootloader/kernel/init/shell timestamps | Provisional, unverified |
| Application launch | DAYMATE shell and core apps cold launch ≤2.0 s median, p95 ≤3.0 s | 10 runs per app, Perfetto/System trace | Provisional, unverified |
| Voice activation latency | Push-to-talk press → capture ready ≤150 ms median, ≤300 ms p95. Wake-word end → detection ≤500 ms median, ≤1 s p95 | 30 utterances per configuration; audible/visual marker in trace | Provisional, unverified |
| Speech recognition latency | End of speech → final transcript ≤1.0 s median, ≤2.0 p95 for commands up to 5 s; first partial result ≤300 ms where streaming is supported | 30 utterances per language/category, network disabled | Provisional, unverified |
| UI responsiveness | p95 frame time ≤16.7 ms; frames >32 ms <1% of captured frames; input-to-draw ≤100 ms | Perfetto frame timeline, touch/keyboard/mouse traces, reduced-motion on and off | Provisional, unverified |
| System image size | Final hybrid ISO ≤2 GB; system+vendor uncompressed ≤4 GB; initial voice model payload ≤300 MB | Image inspection and build manifest; any growth must be justified | Provisional, unverified |
| Wake-word false activation | ≤1 false activation per hour of silence/noise in bench | At least 1 hour per configuration | Provisional, unverified |

### 7.1 Baseline-relative gates (after baseline exists)

| Area | Gate |
|---|---|
| Cold boot to shell ready | no more than +10% versus unmodified baseline |
| Shell/core app cold launch | no more than +10% versus baseline |
| Idle RAM | no more than +15% versus baseline |
| Idle CPU | no sustained increase that prevents idle |
| Image size | tracked; growth must be justified |
| Voice metrics | must meet the provisional absolute targets or a revised, explicitly approved target |

### 7.2 Measurement discipline

Every run records: exact AOSP tag, DAYMATE patch revisions, kernel tag/config, build variant, VM/hardware profile, RAM/CPU allocation, network state, accessibility settings, language/locale, model versions and checksums, number of runs, median and p95, and trace files. No performance claim is published without this evidence.

---

## 8. TASK 7 — Exact implementation order

Dependencies are strict. A failed gate stops the programme; no gate is skipped.

| # | Step | Depends on | Acceptance test / gate |
|---|---|---|---|
| 1 | Build and validate Android 16 baseline | Approval D1–D6, build host ready | Exact tag synced and recorded; `aosp_cf_x86_64_*` and/or `aosp_x86_64` build completes; image boots; ADB works; display/input/audio/storage checked; baseline measurements recorded |
| 2 | Establish custom x86_64 PC boot foundation | Step 1 passed | `daymate_x86_64` product config created; `android16-6.12` x86_64 kernel boots with PC defconfig; initramfs/fstab and SELinux-enforcing boot verified |
| 3 | Validate hardware and installation path | Step 2 passed | Live boot and install-to-disk succeed in an approved VM; data partition persists across reboot; recovery path works; hardware matrix document started |
| 4 | Develop DAYMATE desktop shell | Step 3 passed | Taskbar, launcher, quick settings, notification centre, shortcuts, keyboard/mouse/touch input and microphone status work |
| 5 | Integrate adaptive interface | Step 4 passed | One shell adapts across compact/medium/expanded widths and touch/pointer/keyboard input; tablet and desktop layouts both usable |
| 6 | Develop offline voice infrastructure | Step 5 passed | Push-to-talk, visible mic state, VAD, offline ASR, locale handling and offline TTS work with network disabled; latency/RAM/CPU measured |
| 7 | Develop NLU and safe action engine | Step 6 passed | English and Hindi fixtures parsed; typed allow-list, permissions, confirmation, clarification and cancellation all pass safety tests |
| 8 | Integrate system applications and services | Step 7 passed | App open/search, notes, tasks, reminders, approved notification reading, settings navigation, approved file access and media control work by voice and touch; no silent sensitive actions |
| 9 | Implement accessibility and privacy | Step 8 passed | Large text, high contrast, focus indicators, screen-reader semantics, spoken navigation, captions, reduced motion, mic controls and data deletion all pass checklist |
| 10 | Optimise performance | Step 9 passed | All provisional/baseline-derived budgets met or an explicit approved revision recorded; regressions fixed and re-tested |
| 11 | Generate the PC ISO | Step 10 passed | Bootable hybrid ISO generated from source with checksum and build manifest; UEFI and BIOS boot both work in VM |
| 12 | Run release validation | Step 11 passed | Fresh boot, install-to-disk, offline behavior, recovery, accessibility, security and license checks pass; release notes and test report published |

### 8.1 Detailed Phase 1 work sequence (steps 1–3 expanded)

| Sub-step | Action | Evidence / exit criteria |
|---|---|---|
| P1.0 | Obtain explicit approvals in `PHASE_1_DECISIONS.md` | All required decision checkboxes approved |
| P1.1 | Record exact tag, manifest URL/revision and manifest hash; create a build manifest template | Manifest hash and source log saved in documentation |
| P1.2 | Prepare approved Linux build host and storage; install only approved tools | Tool versions and license sources recorded |
| P1.3 | Sync AOSP at `refs/tags/android-16.0.0_r4` | Sync log; no unexpected version substitution |
| P1.4 | Sync/select `android16-6.12` kernel baseline | Kernel tag/config recorded |
| P1.5 | Build unmodified Cuttlefish x86_64 target; optionally generic `aosp_x86_64` | Build completes; output path recorded |
| P1.6 | Boot the unmodified target in approved environment | Boot log, screenshot, ADB connection |
| P1.7 | Validate display, input, audio, storage, network and ADB | Hardware interface checklist |
| P1.8 | Measure baseline performance using the fixed procedure | Median/p95 results, trace files, no claims beyond measured data |
| P1.9 | Gate review: baseline accepted or failures documented and fixed | Explicit pass/fail record |
| P1.10 | Study Android-x86 `android_x86_64` / `iso_img` structure as reference only | Reference notes; no code copied without license review |
| P1.11 | Create `daymate_x86_64` product and PC kernel config fragments | Product files under `device/daymate/x86_64/` |
| P1.12 | Integrate initramfs, fstab, boot params, GRUB2/UEFI and BIOS assets | Boot assets present and reviewed |
| P1.13 | Generate a **test** ISO only after approval | ISO file and SHA-256 generated inside approved storage |
| P1.14 | Boot test ISO in VM; test live boot and install-to-disk | Both paths pass; logs and known limitations recorded |
| P1.15 | Phase 1/1A final report | Evidence pack and next-gate decision |

---

## 9. Sources used for this plan

- <https://source.android.com/docs/setup/reference/build-numbers> — build IDs, tags, API levels, security patch levels
- <https://android.googlesource.com/platform/manifest/+/refs/tags/android-16.0.0_r4/default.xml> — exact manifest revision and superproject
- <https://android.googlesource.com/platform/build/+/android-16.0.0_r4/target/product/AndroidProducts.mk> — x86_64 products at the exact tag
- <https://android.googlesource.com/device/google/cuttlefish/+/android-16.0.0_r4/AndroidProducts.mk> — Cuttlefish x86_64 products and lunch choices
- <https://source.android.com/docs/setup/build/building> — build flow and targets
- <https://source.android.com/docs/setup/start/requirements> — hardware, OS, package and prebuilt toolchain requirements
- <https://source.android.com/docs/devices/cuttlefish> — Cuttlefish purpose and limitations
- <https://source.android.com/docs/core/architecture/kernel/gki-release-builds> — Android 16 kernel family
- <https://source.android.com/docs/setup/build/building-kernels> — x86_64 kernel build guidance
- <https://source.android.com/docs/setup/contribute/licenses> — AOSP licensing policy
- <https://www.android-x86.org/source.html> — older PC ISO reference, target names and `iso_img`
- <https://github.com/k2-fsa/sherpa-onnx>, <https://github.com/alphacep/vosk-api>, <https://alphacephei.com/vosk/models>, <https://github.com/snakers4/silero-vad>, <https://github.com/dscripka/openWakeWord>, <https://github.com/espeak-ng/espeak-ng>, <https://github.com/OHF-Voice/piper1-gpl> — voice candidates and licenses

---

## 10. This plan does not authorize

- downloading AOSP, kernel, models or SDK packages;
- installing software or changing system configuration;
- creating or modifying VMs or changing host hypervisor settings;
- modifying the Android 9 reference ISO;
- generating keys, certificates, passwords or tokens;
- starting any build or writing any platform source outside documentation;
- claiming a bootable ISO or performance result before it is generated and measured.

**Phase 1 starts only after explicit approval of `PHASE_1_DECISIONS.md`.**

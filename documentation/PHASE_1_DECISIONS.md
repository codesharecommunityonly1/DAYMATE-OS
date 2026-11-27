# DAYMATE OS — Phase 1 Decisions and Approval Register

**Phase:** Phase 1 planning only — implementation has NOT started  
**Date:** 2026-11-27  
**Related plan:** `PHASE_1_EXECUTION_PLAN.md`  
**Status:** Planning decisions and technical direction recorded on 2026-11-27. Implementation remains NOT authorized. AOSP sync/downloads, package installations, builds, VM creation/modification, system changes, PC ISO development, voice implementation, and credential/key generation are blocked pending separate explicit authorization.

---

## 1. How to use this document

This document separates three things:

1. **Recommended decisions** — what I advise we adopt.
2. **Decisions requiring your approval** — choices you must make before work can begin.
3. **Future gates** — decisions that must be made later, after evidence exists.

Nothing in this file authorizes a download, installation, build, VM change, ISO change, system configuration change, credential, key, certificate, or physical installation.

You can approve by replying with the decision IDs, for example:

```text
I approve D0, D1, D2, D3, D4(dedicated local Linux), D5, D6(Cuttlefish on approved Linux host), D8, D9, D10, D11, D12, D13.
I do not approve D7 yet.
```

Partial approval is valid. If a decision is not explicitly approved, it stays blocked.

---

## 2. Recommended decisions — summary

| ID | Recommendation | Why it matters | Approval needed to act? |
|---|---|---|---|
| D0 | Accept the two Phase 1 planning documents as the current plan; preserve all Phase 0 reports unchanged. | Gives a stable reference without changing earlier research. | **Yes** |
| D1 | Fix the Android foundation to AOSP `android-16.0.0_r4`, API 36, build `BP4A.251205.006`, SPL `2025-12-05`, kernel family `android16-6.12`. | Prevents silent replacement with Android 16 QPR2, Android 17, Android-x86 11, or Android 9. | **Yes** |
| D2 | Use two targets: Cuttlefish x86_64 for framework validation first, then a custom `daymate_x86_64` PC product for the real ISO. | A virtual device is not a PC operating system; both are needed for different reasons. | **Yes** |
| D3 | Start Phase 1 with the unmodified Android 16 baseline only; do not begin the PC ISO port until that baseline boots and passes its gate. | Reduces the chance of debugging platform and PC-specific problems at the same time. | **Yes** |
| D4 | Use an approved Linux build host with at least 64 GB RAM and at least 400 GB SSD storage. Choose dedicated local Linux or approved remote Linux. | The original lightweight environment is not suitable for a full AOSP build. | **Yes — host must be selected** |
| D5 | Allow only the specific source/tool/model downloads listed in this document, recorded with URL, version, purpose and checksum. | Keeps the supply chain controlled and avoids surprise large downloads. | **Yes** |
| D6 | Use an approved VM/test path; do not change host hypervisor settings, do not modify any existing virtual machine, and do not install to physical disk during Phase 1. | Protects the host environment while still allowing test evidence. | **Yes — method must be selected** |
| D7 | After the baseline gate, authorize exploratory work on the custom PC product, kernel boot chain, installer and test ISO. | There is no official Android 16 x86_64 PC ISO target; this work is required. | **Yes, later gate** |
| D8 | Accept the voice architecture: push-to-talk first, local wake word second, offline ASR/TTS, deterministic local NLU, replaceable adapters. | Keeps core behavior private, offline and testable. | **Yes for architecture; engine models are a later gate** |
| D9 | Treat the listed performance numbers as provisional targets only, not claims. | No baseline or measurement exists yet. | **Yes** |
| D10 | Accept the safety policy: typed action allow-list, permissions, confirmation, clarification, cancellation, visible mic state, accessibility-first design, no arbitrary AI shell commands, no silent sensitive actions. | Protects the user and preserves Android's security model. | **Yes** |
| D11 | Keep the Android 9 ISO immutable and reference-only; do not copy permissive SELinux boot flags or final `test-keys`. | The old ISO is evidence and a teaching reference, not the secure shipping base. | **Yes** |
| D12 | Generate no signing keys, Secure Boot keys, certificates, passwords, tokens or cloud credentials in Phase 1. Signing is a separate release gate. | Signing material needs a deliberate ownership, storage and recovery plan. | **Yes** |
| D13 | Record licenses and attribution for every included dependency; GPL-3.0 components need explicit acceptance before inclusion in a release ISO. | Avoids license surprises in the final distribution. | **Yes** |

---

## 3. Decisions requiring approval

### D0 — Planning baseline

**Recommendation:** Approve `PHASE_1_EXECUTION_PLAN.md` and `PHASE_1_DECISIONS.md` as the current planning baseline. Keep all seven Phase 0 reports unchanged. Treat `01`–`04` reports as historical background only.

- [x] APPROVED D0 — accept planning baseline
- [ ] Rejected / changes requested

---

### D1 — Exact Android foundation

**Recommendation:** Freeze the foundation as:

```text
Platform:          Android 16 AOSP
API level:         36
Tag:               android-16.0.0_r4
Manifest URL:      https://android.googlesource.com/platform/manifest
Manifest revision: refs/tags/android-16.0.0_r4
Build ID:          BP4A.251205.006
Security patch:    2025-12-05
Kernel family:     android16-6.12
```

Do not silently change to:

```text
Android 16 QPR2 / API 36.1
Android 17 / API 37
Android-x86 11 / r-x86
Android 9 / pie-x86
```

Any later change needs a new explicit decision and an updated manifest record.

- [x] APPROVED D1 — freeze Android 16 AOSP, API 36, `android-16.0.0_r4`, documented manifest revision, `BP4A.251205.006`, SPL `2025-12-05`, kernel family `android16-6.12`
- [ ] Rejected / alternative chosen

---

### D2 — Two-target strategy

**Recommendation:**

1. **Target A — validation target:** build and boot an official Cuttlefish x86_64 Android 16 target first.
2. **Target B — shipping target:** create a separate `daymate_x86_64` PC product with its own kernel, bootloader, installer and ISO path after Target A passes.

Important clarification: `aosp_cf_x86_64_pc` is a Cuttlefish virtual device with a PC form factor. It is **not** the final DAYMATE PC ISO.

- [x] APPROVED D2 — Target A: Cuttlefish x86_64 baseline validation; Target B: custom `daymate_x86_64` PC OS later
- [ ] Rejected / alternative strategy chosen

---

### D3 — Phase 1 starting scope

**Recommendation:** The first approved implementation slice is only:

```text
P1.1  record manifest/tag evidence
P1.2  prepare approved build host and tools
P1.3  sync AOSP at the exact tag
P1.4  select/sync android16-6.12 kernel baseline
P1.5  build unmodified Cuttlefish/generic x86_64 target
P1.6  boot unmodified target
P1.7  validate display/input/audio/storage/network/ADB
P1.8  measure baseline performance
P1.9  gate review
```

The PC product, ISO and installer work begin only after P1.9 passes, unless you explicitly authorize overlap.

- [x] APPROVED WITH RESTRICTIONS D3 — P1.1–P1.9 only
- [x] Do not begin PC ISO development, custom PC product implementation, DAYMATE shell development, or voice implementation during Phase 1
- [x] P1.2 onward remains blocked until a suitable build host is selected and separately authorized
- [ ] Early PC ISO exploration after P1.5 — NOT approved
- [ ] Rejected / changes requested

---

### D4 — Build host selection

**Recommendation:** Use one of these:

| Choice | Minimum requirements | Notes |
|---|---|---|
| **Dedicated local Linux machine (recommended)** | Ubuntu 22.04/24.04 class, ≥64 GB RAM, ≥400 GB fast SSD, 8+ cores preferred, KVM if running Cuttlefish locally | Best control and repeatability |
| **Approved remote Linux host** | Same minimums, private access, transfer plan for artifacts, cleanup plan | Needs explicit credential/access approval; recurring cost may apply |
| **Pause until hardware is available** | No implementation | Safe but delays Phase 1 |
| **Local coordination host (for example WSL2)** | Not recommended for full build | Only acceptable for light coordination/testing after separate approval |

The build host is not the final product hardware. The original lightweight environment does not define DAYMATE OS.

- [ ] Dedicated local Linux machine — selected/authorized only after separate approval
- [ ] Approved remote Linux host — NOT approved
- [x] PAUSE — pause full baseline implementation until suitable dedicated Linux build machine access exists
- [ ] Local coordination host for a full AOSP build — NOT approved
- [ ] Other: ______________________
- [x] Do not provision a remote/cloud server
- [x] Do not recommend paid hosting or hardware purchases without discussing free and low-cost alternatives first

---

### D5 — Downloads and storage

**Recommendation:** Approve downloads only in controlled batches, each recorded with source URL, version/tag, purpose, approximate size, and SHA-256 after download.

See section 7 for the full download list and section 6 for storage estimates.

- [ ] AOSP source sync (~250 GB class checkout) — NOT approved
- [ ] Kernel source/build assets — NOT approved
- [ ] Build packages/tools for selected Linux host — NOT approved
- [ ] Cuttlefish/host test dependencies — NOT approved
- [ ] `adb`, Perfetto and other test/measurement tools — NOT approved
- [ ] Voice runtime/model downloads — NOT approved
- [ ] ISO tooling downloads — NOT approved
- [x] Approve none yet — exact download categories, destinations and estimated sizes must be approved separately after build host selection
- [x] No firmware, fonts, icons, sounds, other assets, or additional binaries approved

---

### D6 — VM and test environment

**Recommendation:** Use an approved Linux/KVM or Cuttlefish environment for the primary baseline. On a local coordination host, only create a new, isolated test VM if explicitly approved. Do not change host hypervisor settings or modify any existing virtual machine.

| Choice | Meaning |
|---|---|
| **Cuttlefish on approved Linux host (recommended)** | Best match for current AOSP validation |
| **New isolated VM on a local coordination host for light tests** | Limited by available resources; not a full build host |
| **Approved remote VM/cloud instance** | Needs access approval and artifact transfer plan |
| **No VM changes yet** | Planning/documentation only |
| **Other** | Describe: ______________________ |

- [x] METHOD SELECTED, EXECUTION DEFERRED — intended method: Cuttlefish on an approved Linux/KVM host
- [x] Do not create or modify any VM yet
- [x] Do not change host hypervisor settings
- [x] Do not modify any existing virtual machine
- [x] Do not attach, boot or modify the Android 9 reference ISO
- [x] Physical install is not approved in Phase 1

---

### D7 — PC ISO port path

**Recommendation:** After the Android 16 baseline passes, authorize work on the custom PC product:

```text
device/daymate/x86_64/
android16-6.12 x86_64 kernel fragments/modules
initramfs + fstab + boot parameters
GRUB2/UEFI + ISOLINUX/SYSLINUX
SquashFS or equivalent ISO payload
live boot + install-to-disk + recovery
hybrid ISO + SHA-256 + build manifest
```

This is required because no official Android 16 AOSP PC ISO target exists. It should not be started before the baseline gate unless you explicitly allow overlap.

- [ ] Approve D7 as a later gate after baseline passes — deferred pending G1 and explicit next-phase approval
- [ ] Approve early exploratory design only now — NOT approved
- [x] Do not approve PC ISO port work yet
- [ ] Other: ______________________

---

### D8 — Voice architecture and model gate

**Recommendation:** Accept the architecture now; select exact engines/models later after license and benchmark review.

```text
Activation:   push-to-talk first, local wake word second
VAD:          Silero VAD shortlist
ASR:          sherpa-onnx shortlist; Vosk small models as comparator
Language:     explicit locale first; spoken language ID only if needed
NLU:          deterministic local grammar/rules
TTS:          AOSP offline TTS first; eSpeak NG/Piper only after license review
Hinglish:     separate fixtures; no claim until measured
```

Rules:

- Core voice works with network disabled.
- No Wispr Flow or cloud dictation inside DAYMATE OS.
- No large model is always loaded; only an optional user-controlled wake-word detector may be always active.
- Exact model download is a separate approval gate.

- [x] APPROVED ARCHITECTURE ONLY — push-to-talk first, local wake word second, offline ASR/TTS, deterministic local NLU, replaceable adapters
- [ ] Shortlist benchmark/model downloads — NOT approved
- [ ] Voice implementation or benchmarks — NOT approved
- [ ] GPL component inclusion — NOT approved; separate acceptance required
- [x] Do not begin voice work yet

---

### D9 — Performance targets

**Recommendation:** Accept the numbers in section 7 of `PHASE_1_EXECUTION_PLAN.md` as provisional targets, not measured results. They are finalized only after the unmodified Android 16 baseline boots and repeatable traces exist.

- [x] APPROVED D9 — provisional performance targets only
- [x] Do not present them as achieved results without measurements
- [ ] Replace with different targets: ______________________

---

### D10 — Safety, accessibility and offline policy

**Recommendation:** Accept these non-negotiable rules:

- no mandatory account or cloud dependency for core features;
- no arbitrary AI-generated shell commands;
- typed action allow-list only;
- permission checks before actions;
- confirmation for consequential actions;
- clarification on low confidence;
- visible microphone state and user-controlled mute;
- no silent message sending, file deletion or purchase-like actions;
- large text, high contrast, focus indicators, semantics, spoken navigation, captions and reduced motion are first-class requirements;
- one adaptive shell, not separate inaccessible products.

- [x] APPROVED D10 — safety, accessibility, offline-first, privacy and allowlisted-action requirements are mandatory
- [ ] Rejected / changes requested

---

### D11 — Reference ISO and security baseline

**Recommendation:**

- Keep `android-x86_64-9.0-r2.iso` unchanged and reference-only.
- Do not use Android 9 as the final base.
- Do not copy Android-x86's `androidboot.selinux=permissive` guidance.
- Do not ship final images with `test-keys`.
- Keep SELinux enforcing.
- Do not claim verified boot until a PC-specific integrity design exists.

- [x] APPROVED D11 — Android 9 ISO immutable/reference-only; no permissive SELinux; no final `test-keys`
- [ ] Rejected / changes requested

---

### D12 — Credentials, keys and signing

**Recommendation:** Generate no credentials or signing material in Phase 1.

- [x] APPROVED D12 — no signing keys, SSH keys, certificates, passwords, tokens, cloud credentials or other secrets may be generated or configured
- [x] No remote login credentials will be created
- [x] No Secure Boot or release signing work in Phase 1
- [x] Signing is a separate future approval gate

---

### D13 — Licensing and attribution

**Recommendation:** Maintain a license register for every included artifact. AOSP is mostly Apache 2.0, but exceptions exist. The Linux kernel is GPLv2 with system exceptions. GRUB2, eSpeak NG and Piper have GPL-family obligations. Model licenses must be checked individually.

- [x] APPROVED D13 — maintain dependency and license register
- [x] Separate approval required before including unresolved-license or GPL-3.0 components in a release
- [ ] GPL-3.0 component inclusion in release ISO — NOT approved
- [x] No third-party fonts/icons/sounds/models without recorded source and license

---

## 4. Technical risks

These are risks, not failures. None has been resolved by writing this document.

| Risk | Impact | Current mitigation / gate | Status |
|---|---|---|---|
| No official Android 16 x86_64 PC ISO target exists | The shipping OS needs custom port work | Two-target strategy; PC product only after baseline gate | Open |
| Full AOSP build needs more RAM/disk than a lightweight environment | Build may fail or be impractically slow | Approved Linux build host with ≥64 GB RAM and ≥400 GB SSD | Open |
| Physical PC hardware support is broad | Kernel modules, firmware, graphics, audio and power may need per-device work | Start with conservative reference hardware; build hardware matrix; no broad compatibility claim | Open |
| UEFI/BIOS boot path complexity | ISO may not boot on all machines | Test both paths in approved VM; no Secure Boot claims during development | Open |
| Installer can damage an existing OS if mishandled | Data loss risk | Installer only in isolated VM first; explicit confirmation prompts; physical install not approved in Phase 1 | Open |
| Host hypervisor behavior may affect VM runtime behavior | Tests may be unreliable | Prefer Linux/KVM or Cuttlefish; record the approved test environment; no host settings changes without approval | Open |
| Voice accuracy/latency unknown | Core feature may not meet targets | Benchmark shortlist with network disabled; record model versions and checksums; no claims before measurement | Open |
| Hindi/Hinglish coverage unknown | User-facing support may be weaker than intended | Separate fixtures; explicit locale first; no Hinglish claim until measured | Open |
| Mixed licenses may affect distribution | Release could be blocked or require attribution changes | License register; GPL acceptance gate; per-model license checks | Open |
| Performance targets are unverified | Could mislead users | Mark all numbers provisional; publish only measured results | Open |
| Security can be weakened by shortcuts | Final OS could be unsafe | SELinux enforcing, no test-keys, no permissive boot flags, typed actions, no arbitrary shell commands | Open |
| Android Verified Boot on PC installer is not automatic | False security claims | No verified boot claim until PC-specific design is tested | Open |
| AOSP excludes Google Mobile Services | Some apps/services unavailable | Design fully offline/GMS-free; proprietary GMS requires separate approval | Open |
| Security patch level becomes stale over time | Long-term maintenance burden | Fixed SPL now; any update requires explicit tag change and rebuild | Open |
| Large downloads can fail or be corrupted | Wasted time and unreliable builds | Record URLs, versions, sizes and SHA-256; retry only with verification | Open |

---

## 5. Dependencies

### 5.1 Source and platform dependencies

| Dependency | Purpose | Approval status |
|---|---|---|
| AOSP `platform/manifest` at `refs/tags/android-16.0.0_r4` | Exact platform source baseline | Not approved |
| AOSP source projects referenced by manifest | Full Android 16 platform source | Not approved |
| Kernel `android16-6.12` family | x86_64 GKI baseline | Not approved |
| Cuttlefish source/host packages | Validation target | Not approved |
| Android-x86 source, `android_x86_64` and `iso_img` | Reference only | Not approved for download/copy |
| Existing Android 9 ISO | Read-only reference already inspected | Must remain unchanged |

### 5.2 Build and test tools

| Dependency | Purpose | Approval status |
|---|---|---|
| Linux host OS packages | Build environment | Not approved |
| `repo`, Git, Python, Make/Ninja, Clang, JDK prebuilts | AOSP build | Not approved |
| `adb`, `fastboot`, Perfetto | Debug and measurement | Not approved |
| Kernel build tools | Kernel config/build | Not approved |
| QEMU/KVM or approved VM tools | Boot/testing | Not approved |
| `xorriso`/`mkisofs`, `mtools`, `squashfs-tools`, `syslinux-utils` | ISO generation | Not approved |

Android 16's manifest includes prebuilt JDK 21/JDK 25 and Clang paths. Do not install OpenJDK 8 for the Android 16 platform build; that earlier assumption belonged to the Android 9 reference.

### 5.3 Voice dependencies

| Dependency | Purpose | Approval status |
|---|---|---|
| sherpa-onnx runtime | Unified offline ASR/VAD/TTS shortlist | Not approved |
| Vosk small English/Hindi models | Benchmark comparator | Not approved |
| Silero VAD | Voice activity detection shortlist | Not approved |
| openWakeWord | Wake-word shortlist | Not approved |
| AOSP offline TTS | First TTS option | To be tested in baseline |
| eSpeak NG / Piper | Optional TTS only after license review | Not approved for release |
| Hindi/English model weights | Runtime input | Exact artifacts not approved |

### 5.4 Non-code dependencies

| Dependency | Purpose | Approval status |
|---|---|---|
| Build host storage | Checkout, build output, ccache, VMs | Not provisioned |
| Approved VM disk space | Test images | Not created |
| Documentation/trace storage | Evidence pack | Not created |
| Third-party fonts/icons/sounds | UI assets | Not downloaded |
| Firmware blobs | Hardware enablement | Not downloaded; license review required |

---

## 6. Storage and compute estimates

### 6.1 Original environment — reference only

The original environment was used for planning, documentation, light analysis and limited testing only. Exact host hardware, operating-system build, installed tool versions, free-space figures, and hypervisor configuration are intentionally omitted from this public document.

| Item | Classification |
|---|---|
| Suitability | Planning, documentation, light analysis and limited testing only |
| Full-build suitability | Not suitable as the primary Android build host |
| Role in product decisions | None; build-host sizing and product hardware targets are defined independently |

### 6.2 Recommended build host

| Item | Minimum / recommendation |
|---|---|
| OS | 64-bit Linux with glibc ≥2.17; Ubuntu 22.04/24.04 class preferred |
| RAM | **≥64 GB** required for baseline planning; more preferred |
| Storage | **≥400 GB fast SSD** free; 500–700 GB comfortable with ccache and VMs |
| CPU | 8+ physical cores preferred; 16+ better |
| Virtualization | KVM if Cuttlefish/VM tests run locally |
| Network | Stable source for initial sync; offline operation remains a product requirement |

### 6.3 Planning estimates

| Item | Estimate | Notes |
|---|---:|---|
| AOSP checkout | ~250 GB | Official checkout guidance |
| Build output | ~150 GB | Official build guidance |
| ccache | 20–50 GB | Optional |
| Kernel source/build | 5–15 GB | Depends on checkout method |
| Test VM disk images | 32–64 GB each | Multiple VMs increase total |
| Initial voice model payload | <0.5 GB target | Not yet selected |
| Final hybrid ISO | ≤2 GB target | Provisional, not measured |
| Practical total working storage | 500–700 GB | Safer planning envelope |

### 6.4 Build time expectations

Published AOSP examples range from under an hour on very large machines to many hours on smaller machines. These are examples, not guarantees, and must not be turned into DAYMATE promises. Actual time depends on hardware, storage, build variant, cache and target.

---

## 7. Downloads requiring approval

No item in this list has been downloaded.

| # | Download | Source | Approx. size | Approval gate | Record to keep |
|---|---|---|---:|---|---|
| 1 | `repo` launcher / build packages | Official AOSP/Linux distribution sources | Small–medium | D5 | URL, version, checksum |
| 2 | AOSP manifest and source tree | `android.googlesource.com` | ~250 GB | D5 | Tag, manifest URL/revision, manifest hash |
| 3 | AOSP prebuilt toolchain | Included in AOSP tag manifest | Included in checkout | D5 | Paths/versions from synced tree |
| 4 | Kernel `android16-6.12` source/config | Official kernel manifest/Gitiles | 5–15 GB | D5 | Branch/tag, commit, checksums where applicable |
| 5 | Cuttlefish host packages | Official AOSP docs/packages | Medium | D5/D6 | Package versions, source |
| 6 | `adb`, Perfetto, debug tools | Official Android sources/packages | Small–medium | D5 | Version, checksum |
| 7 | GRUB2/UEFI assets | GNU/official distro packages | Small | D7/ISO gate | Package version, license |
| 8 | ISOLINUX/SYSLINUX assets | Official project/distro | Small | D7/ISO gate | Package version, license |
| 9 | `xorriso`/`mkisofs`, `mtools`, `squashfs-tools` | Official distro packages | Small | D7/ISO gate | Package version, license |
| 10 | sherpa-onnx runtime/models | Official repository/model host | TBD | D8 voice gate | URL, model version, checksum, license |
| 11 | Vosk models | Official model host | ~36–42 MB per small model class | D8 voice gate | URL, checksum, license |
| 12 | Silero VAD / openWakeWord assets | Official repositories | Small | D8 voice gate | URL, version, checksum, license |
| 13 | eSpeak NG / Piper | Official repositories | Small/medium | D8 + license gate | URL, version, license |
| 14 | Fonts/icons/sounds/images | Preferred Apache 2.0/MIT or project-created | Small | Separate asset gate | Source, author, license |
| 15 | Firmware blobs | Device/vendor-specific | Varies | Hardware-enablement gate | Source, license, checksum |

Rules:

- Prefer official sources.
- Record URL, exact version/tag, purpose, size and SHA-256 after download.
- Do not use paid services without separate approval.
- Do not execute untrusted scripts without review and approval.
- Do not download models or binaries "just in case".

---

## 8. System changes requiring approval

No system change is approved by this document.

| Change | Approval needed |
|---|---|
| Installing Linux on a dedicated build machine | Yes |
| Provisioning a remote Linux host | Yes |
| Installing/upgrading build packages | Yes |
| Creating project users/groups or SSH login material | Yes |
| Creating `OUT_DIR` or large storage volumes | Yes |
| Changing host hypervisor or virtualization settings | Yes |
| Creating/modifying/deleting VMs | Yes |
| Changing VM network settings | Yes |
| Mounting or attaching images/ISOs | Yes, except read-only inspection already completed in Phase 0 |
| Changing firewall/proxy/network settings | Yes |
| Changing boot order or Secure Boot settings | Yes |
| Installing DAYMATE to physical disk | Yes, later gate only |
| Generating keys/certificates/tokens/passwords | Yes, separate gate |
| Modifying the Android 9 reference ISO | **Not approved** |

---

## 9. Future signing and verified boot requirements

### 9.1 No signing material now

In Phase 1:

- no Android platform signing keys;
- no APK signing keys;
- no AVB/Verified Boot keys;
- no UEFI Secure Boot keys;
- no OTA/update signing keys;
- no SSH keys;
- no cloud credentials;
- no passwords, tokens or certificates.

The unmodified AOSP baseline may use AOSP test keys in an isolated test image, but those keys must never be treated as release keys.

### 9.2 Release gate questions to answer later

Before any release ISO:

1. Who owns the keys?
2. Where are they stored offline?
3. How are they backed up?
4. How are they revoked or rotated?
5. Is UEFI Secure Boot supported, ignored, or documented as disabled?
6. Is Android Verified Boot meaningful for this PC installer path?
7. How are updates signed and verified?
8. How are recovery and rollback protected?
9. How are keys kept off shared or remote build systems?
10. What happens if a key is lost or compromised?

### 9.3 Required decision before signing work

Signing work may begin only after a separate `SIGNING_POLICY.md` or equivalent document is created and explicitly approved.

---

## 10. Approval gates

| Gate | Name | When | Required evidence |
|---|---|---|---|
| G0 | Planning approval | Now | Decisions recorded; this is NOT implementation authorization. Build remains blocked by D4 PAUSE, D5 NOT APPROVED, and D6 execution deferred. |
| G1 | Android 16 baseline passed | After P1.9 | Exact tag log, build log, boot log, screenshots, ADB check, baseline measurements |
| G2 | PC boot/ISO foundation passed | After P1.14 | Product files, kernel boot log, live boot, install-to-disk, recovery, test ISO SHA-256 |
| G3 | Voice model/license gate | Before voice model download | License table, benchmark plan, exact model URLs/checksums |
| G4 | Accessibility and safety gate | Before user-facing release | Accessibility checklist, safety tests, mic privacy tests |
| G5 | Signing/release gate | Before any release image | Signing policy, key custody plan, verified boot decision, license audit |
| G6 | Physical installation gate | Before installing on another computer | Stable VM evidence, installer confirmation flow, backup/recovery plan |

---

## 11. Current authorization position

**Recorded on 2026-11-27 after user decision.**

Approved planning decisions and technical direction:

- [x] D0 — planning baseline
- [x] D1 — exact Android 16 foundation
- [x] D2 — two-target strategy
- [x] D3 — P1.1–P1.9 only, with restrictions
- [x] D6 — method selected as Cuttlefish on approved Linux/KVM host; execution deferred
- [x] D8 — architecture accepted only; no downloads, benchmarks, implementation, or GPL inclusion
- [x] D9 — performance targets understood as provisional
- [x] D10 — safety, accessibility and offline policy accepted as mandatory
- [x] D11 — reference ISO and security baseline accepted
- [x] D12 — no credentials/keys in Phase 1
- [x] D13 — licensing process accepted

Deferred, paused or not approved:

- [ ] D4 — PAUSE; no local coordination host full build; no remote/cloud provisioning
- [ ] D5 — downloads and source sync NOT approved
- [ ] D6 execution — no VM creation/modification yet
- [ ] D7 — deferred until G1 passes and explicit next-phase approval
- [ ] D8 voice downloads, benchmarks, implementation, and GPL inclusion — NOT approved

Current effect:

- Phase 1 implementation is blocked.
- Only non-destructive planning documentation is permitted.
- P1.2 onward remains blocked until a suitable dedicated Linux build host is selected and separately authorized.
- No AOSP sync, downloads, package installs, builds, VM changes, system changes, PC ISO work, voice work, or credentials.

Requirements for resuming Phase 1 baseline work:

1. User confirms access to a suitable dedicated Linux build machine and explicitly authorizes its use.
2. User approves exact download categories, destinations, and estimated sizes.
3. User explicitly authorizes VM/Cuttlefish execution on that host.
4. User confirms continued restrictions: no credentials/signing, no reference ISO changes, and no PC ISO, voice, or DAYMATE shell implementation.
5. Only then may P1.2 begin.

---

## 12. Approval record

Fill this in only after a real decision is given.

```text
Approval given by:        User / project owner
Date/time:                2026-11-27 (time not provided)
Approved for planning:    D0, D1, D2, D3 (restricted), D6 (method only), D8 (architecture only), D9, D10, D11, D12, D13
Paused/deferred/blocked:  D4 PAUSE, D5 NOT APPROVED, D6 execution deferred, D7 DEFERRED, D8 downloads/benchmarks/implementation/GPL inclusion NOT APPROVED
Build host selected:      None; paused pending suitable dedicated Linux build machine
VM/test method selected:  Cuttlefish on approved Linux/KVM host; no VM created or modified
Download limits:          None approved; exact categories, destinations and sizes require separate approval
Explicit exclusions:      no AOSP sync/downloads, installs, builds, VM changes, host hypervisor changes, existing VM changes, Android 9 ISO boot/attach/modification, PC ISO development, voice implementation, credentials/keys/secrets, physical installation
Next permitted action:    non-destructive planning documentation only; then stop and wait
```

This record records planning authorization only. Implementation authorization remains separate and has not been given.

---

## 13. What this document does not authorize

- downloading AOSP, kernel, tools, models, firmware or assets;
- installing software or provisioning machines;
- creating or modifying VMs;
- changing host hypervisor settings or boot settings;
- modifying the reference ISO;
- generating keys, certificates, passwords, tokens or cloud credentials;
- starting a build;
- producing a final ISO;
- making performance, accuracy, boot-time or compatibility claims;
- installing DAYMATE OS on physical hardware.

**Planning decisions are recorded here. Phase 1 implementation starts only after separate explicit authorization of the build host, downloads, and VM execution.**

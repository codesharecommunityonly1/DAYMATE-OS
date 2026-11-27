# DAYMATE OS — Initial Environment and Android ISO Audit Report

**Date:** 2026-11-27  
**Workspace:** `D:\prototype\DAYMATE OS`  
**Status:** Audit only. No downloads, installs, deletions, VM changes, or modifications to the ISO were performed.  
**ISO inspected:** `D:\prototype\DAYMATE OS\android-x86_64-9.0-r2.iso`

---

## 0. Inspection method and safety notes

The ISO was inspected using read-only techniques:

- Windows `Mount-DiskImage ... -Access ReadOnly` to list and read ISO files; the image was dismounted afterwards.
- Python/gzip/cpio parsing to read `initrd.img` and `ramdisk.img` without extracting them to the workspace.
- WSL2 Ubuntu tools (`unsquashfs`, `debugfs`, `dumpe2fs`) to read `system.sfs` and the embedded `system.img`.
- Temporary analysis copies were placed only in OS temp locations and removed. Verified: no Windows temp copy, no WSL temp image, and the ISO is detached.
- The existing VirtualBox VM named **“astra linux”** was only queried read-only; it was not changed or started.
- No source code was fetched, no packages were installed, no SDK/JDK/NDK was downloaded, and no new ISO was obtained.

**Integrity data for the existing ISO**

| Property | Value |
|---|---|
| Path | `D:\prototype\DAYMATE OS\android-x86_64-9.0-r2.iso` |
| Size | 965,738,496 bytes (~921 MiB) |
| SHA-256 | `F7EB8FC56F29AD5432335DC054183ACF086C539F3990F0B6E9FF58BD6DF4604E` |
| Last write time on host | 2026-04-06 09:18:31 |

Keep this hash as the baseline. Do not overwrite this file.

---

## 1. Existing ISO analysis

### 1.1 Distribution and version

| Item | Finding | Evidence |
|---|---|---|
| Distribution | **Android-x86 9.0-r2** community edition of AOSP Android 9 “Pie” | `.disk/info` = `Android-x86`; ISOLINUX menu title = `Android-x86 Live & Installation CD 9.0-r2`; `scripts/00-ver` = `VER=9.0-r2` |
| Android version | **Android 9 / Pie**, API 28 | `ro.build.version.release=9`, `ro.build.version.sdk=28` in `system/build.prop` |
| Build ID | `PI` | `ro.build.id=PI` |
| Fingerprint | `Android-x86/android_x86_64/x86_64:9/PI/lh03251128:userdebug/test-keys` | `system/build.prop` and `default.prop` |
| Build type | `userdebug`, signed with **test-keys** | `ro.build.type=userdebug`, `ro.build.tags=test-keys` |
| Build date | 2020-03-25 | `ro.build.date=Wed Mar 25 11:28:56 CST 2020` |
| Security patch level | **2018-08-05** | `ro.build.version.security_patch=2018-08-05` — very old |
| Product/device | `android_x86_64` / `x86_64` | `ro.product.name=android_x86_64`, `ro.product.device=x86_64` |
| Characteristics | Tablet | `ro.build.characteristics=tablet` |

### 1.2 Architecture

| Item | Finding |
|---|---|
| Primary ABI | `x86_64` |
| Supported ABIs | `x86_64, x86, armeabi-v7a, armeabi` |
| 32-bit ABI | `x86, armeabi-v7a, armeabi` |
| Zygote | `zygote64_32` — 64-bit primary with 32-bit support |
| ARM compatibility | Native bridge enabled (`libnb.so`, `enable_nativebridge`), useful for ARM-only apps but slower |
| Treble | `ro.treble.enabled=false` — framework and vendor are coupled; updates/ports are harder |

### 1.3 Kernel

| Item | Finding |
|---|---|
| Kernel version string | `4.19.110-android-x86_64-g066cc1d` |
| Build tag | `(lh@android-x86) #1 SMP PREEMPT Wed Mar 25 11:32:46 CST 2020` |
| Compiler string | `gcc version 4.6 20120106 (prerelease) (GCC)` as embedded in the kernel string |
| Kernel file | `/kernel`, 7,511,040 bytes, starts with an MZ/EFI stub header — usable for both BIOS and EFI boot paths |

### 1.4 Boot method

This is a **hybrid ISO** supporting both legacy BIOS and UEFI.

**BIOS path**

- `isolinux/isolinux.bin`, `vesamenu.c32`, `isolinux.cfg`
- Menu title: `Android-x86 Live & Installation CD 9.0-r2`
- Boot entries include:
  - Live CD — run without installation
  - Debug mode
  - Installation — install to hard disk
  - Vulkan support (experimental)
  - No Setup Wizard
  - VESA/no-GPU-acceleration mode
  - Auto Install / Auto Update
  - Boot from local drive

Typical kernel command line:

```text
kernel /kernel
append initrd=/initrd.img root=/dev/ram0 quiet SRC= DATA=
```

Installation uses `INSTALL=1`; debug uses `DEBUG=2`; hardware-safe mode uses `nomodeset vga=ask`.

**UEFI path**

- `efi/boot/BOOTx64.EFI`
- `efi/boot/grubx64.efi`
- `efi/boot/bootia32.efi`
- `boot/grub/grub.cfg` sources `efi/boot/android.cfg`
- GRUB menu title prefix: `Android-x86 9.0-r2`
- Also offers chainloading for other installed OSes.

**Conclusion:** The ISO itself is boot-capable in principle via BIOS or UEFI. Secure Boot would need to be disabled unless you later sign your own build.

### 1.5 ISO contents and system components

Top-level ISO files:

| File | Size | Purpose |
|---|---:|---|
| `kernel` | 7.5 MB | Linux kernel with EFI stub |
| `initrd.img` | 1.36 MB | gzip cpio early boot RAM disk: BusyBox, ntfs-3g, auto-detect/install/mount scripts |
| `ramdisk.img` | 1.91 MB | Android first-stage ramdisk: `init`, `fstab.android_x86_64`, zygote configs, SELinux policy files |
| `install.img` | 3.52 MB | Installer payload |
| `system.sfs` | 942.7 MB | SquashFS 4.0 (gzip) containing `system.img` |
| `isolinux/`, `efi/`, `boot/grub/` | — | Boot loaders, themes, fonts, menus |

`system.sfs` contains one file:

```text
squashfs-root/system.img   2,537,553,920 bytes
```

`system.img` is an ext filesystem labeled `system`:

```text
Linux rev 1.0 ext2 filesystem data, volume name "system" (extents) (large files) (huge files)
Inode count: 155040
Block count: 619520
Filesystem state: clean
```

Selected system apps found in `system.img`:

- Core: `SystemUI`, `Settings`, `Launcher3QuickStep`, `SetupWizard`, `Taskbar`
- Google: `GmsCore`, `GmsCoreSetup`, `GoogleServicesFramework`, `Velvet` (Google Search/Assistant host), `Phonesky` (Play Store), `GoogleLoginService`, `Gmail2`, `Chrome`, `WebViewGoogle`
- Media/utility: `Camera2`, `Gallery2`, `Eleven`, `DeskClock`, `Calendar`, `ExactCalculator`, `NotePad`, `PrintSpooler`, `DocumentsUI`
- Connectivity: `Dialer`, `MmsService`, `TeleService`, `Bluetooth`, `BluetoothMidiService`, `CarrierConfig`
- Input: `LatinIME`, `UserDictionaryProvider`
- Developer/diagnostic: `Development`, `Traceur`, `TermOnePlus`, `CtsShimPrebuilt`, `CtsShimPrivPrebuilt`

Relevant properties:

```text
ro.com.google.gmsversion=9.0_r1
ro.setupwizard.mode=ENABLED
persist.sys.usb.config=adb
ro.secure=1
ro.debuggable=1
ro.adb.secure is not shown as enabled in the inspected default properties
ro.dalvik.vm.native.bridge=0   (build.prop)
ro.dalvik.vm.native.bridge=libnb.so (default.prop / runtime override path)
persist.sys.nativebridge=1 handled by init.android_x86_64.rc
```

### 1.6 Voice, language, and accessibility observations

- Hindi/English/Hinglish **UI strings are not present as a DAYMATE layer**; this is stock AOSP/Android-x86 with `ro.product.locale=en-US`.
- `LatinIME` is present. Hindi keyboard/language pack availability was not verified.
- `Velvet` and `GmsCore` are present, so Google speech/assistant integration is possible, but Android-x86 9 with GMS `9.0_r1` is old and network-dependent. **Offline Hindi ASR/TTS models were not identified.**
- No DAYMATE-specific accessibility layer exists yet. Android 9 does include framework accessibility APIs and TalkBack-compatible services can be installed, but large-text/high-contrast configurations must be implemented as part of DAYMATE.

---

## 2. Is this a viable starting point?

### Verdict: **Conditionally viable for prototyping; not acceptable as the final production base without caveats.**

**Good for:**

- A no-download, immediate reference platform.
- Learning Android-x86 boot/install flow in VirtualBox.
- Prototyping the DAYMATE launcher, voice UI, Hindi/English/Hinglish resources, task/reminder storage, and accessibility behavior as an app layer.
- Validating that x86_64 Android boot works on the target host once virtualization is configured.

**Not good for:**

- A secure, modern, long-term daily-use OS.
- Production branding/signing — it uses `test-keys`.
- A release with current security patches — patch level is 2018-08-05.
- Modern GMS-dependent features — GMS version is old.
- Clean vendor/framework updates — `ro.treble.enabled=false`.

**Recommended use of this ISO:** keep it immutable as the reference/test ISO. Build DAYMATE from a source tree; do not rename this ISO or lightly repack it and call it DAYMATE OS.

---

## 3. Recommended Android base and architecture

### 3.1 Base recommendation

Two-track recommendation:

1. **Prototype track (now, no new downloads):** Android-x86 9.0-r2 x86_64, the inspected ISO.
   - Use only for app-level/UI proof of concept.
   - Label builds as `DAYMATE prototype on Android-x86 9.0-r2`, not as a complete new OS.

2. **Product track (after approval):** Android-x86 source branch **`r-x86` (Android 11)** or a newer maintained AOSP/LineageOS x86 base, target `android_x86_64-userdebug` during development and a properly signed `user/release` build for final images.
   - Android 9/Pie is end-of-life. A modern voice-first accessibility OS should not ship on a 2018 security patch level.
   - If you explicitly choose to stay on Android 9 to avoid new downloads, document the security exception and keep the system offline/local-first.

**Build target:** `android_x86_64-userdebug`  
**Architecture:** `x86_64`, with 32-bit compatibility only where needed.

### 3.2 Modular DAYMATE architecture (planned, not implemented)

```text
AOSP / Android-x86 base
  ├─ Linux kernel + x86 HALs + SurfaceFlinger + Zygote
  ├─ Android framework / Settings / SystemUI / Accessibility APIs
  │
  └─ DAYMATE layer
       ├─ DaymateLauncher        default home; large microphone control
       ├─ DaymateVoiceService    foreground service; wake/continuous listening control
       ├─ DaymateSpeech          ASR + TTS adapters; Hindi/English/Hinglish locale routing
       ├─ DaymateNLU             intent recognition, slot filling, clarification, planner
       ├─ DaymateActions         app launching + supported safe everyday actions
       ├─ DaymateTasks           reminders/tasks; local SQLite/Room storage
       ├─ DaymatePrivacy         local/on-device toggles, data retention, mic indicators
       ├─ DaymateAccessibility   large text, high contrast, screen-reader compatibility
       └─ DaymateSettings        voice, language, accessibility, privacy configuration
```

Design rules to preserve:

- Local-first storage; no cloud dependency required for core flows.
- Confirmation before sensitive actions; clarification when confidence is low.
- Explicit allow-list for voice actions; no arbitrary destructive automation.
- No unnecessary features; add modules only when a tested requirement needs them.
- Keep platform changes separate from app changes so the base can be upgraded.

---

## 4. Recommended VirtualBox target

VirtualBox is installed but not on `PATH`:

- `C:\Program Files\Oracle\VirtualBox\VBoxManage.exe`
- Version: **7.2.22r175245**
- Existing VM: **“astra linux”** (Ubuntu 64-bit, 5,091 MB RAM, 2 CPUs, VMSVGA). Not modified.

### 4.1 Recommended new VM profile (create only after approval)

| Setting | Recommendation |
|---|---|
| Name | `DAYMATE-DEV` |
| Type / version | Linux → `Linux 2.6 / 3.x / 4.x / 5.x (64-bit)` (`Linux26_64`) |
| Firmware | BIOS first (simpler). UEFI only if needed; disable Secure Boot. |
| RAM | 2048 MB initially; up to 3072 MB if host memory allows |
| CPUs | 2 |
| Graphics | VMSVGA, 3D acceleration **off** initially |
| Storage | 16 GB dynamic VDI (8 GB absolute minimum) |
| Optical | Attach the existing ISO read-only |
| Audio | Intel HD Audio |
| Network | NAT for basic use; Bridged or Host-only if you need `adb connect` |
| USB | Not needed initially |
| Snapshot | Take a clean snapshot immediately after first successful boot |

VirtualBox 6.1+ removed the old VBoxVGA mode and dropped the software recompiler; **hardware virtualization is mandatory** for this 64-bit guest. If VMSVGA causes a black screen, test `VBoxSVGA` with 3D off or boot the ISO’s **VESA / No Setup Wizard** entry.

### 4.2 Host virtualization status

There is a conflict that needs a decision before boot testing:

- `VBoxManage list hostinfo` reports: `supports HW virtualization: yes`, `supports nested paging: yes`.
- Windows reports: `HypervisorPresent: True`, **Virtualization-based security: Running**, and `VirtualizationFirmwareEnabled: False`.
- `systeminfo` says a hypervisor has been detected.

Interpretation: VT-x appears present, but Hyper-V/VBS is active on Windows. VirtualBox 7.x can run through the Hyper-V backend, but performance/compatibility may be reduced and some 64-bit guests fail until Hyper-V/VBS is disabled. **I did not start a VM or change boot configuration.** You will need to approve either:

1. running with Hyper-V/VBS active and accepting limitations, or  
2. an admin change such as disabling VBS/Hyper-V for a native VirtualBox backend.

### 4.3 Can it boot?

**Assessment:** statically yes — the ISO has valid BIOS and UEFI boot paths and a 64-bit kernel with the required long-mode support. **Not boot-tested**, because boot testing requires creating/changing a VM, which is outside the “inspect only” instruction. The most likely blocker is the host hypervisor configuration, not the ISO.

---

## 5. Required tools and dependencies

### 5.1 What is already available

| Tool | Version / path | Note |
|---|---|---|
| VirtualBox | 7.2.22 at `C:\Program Files\Oracle\VirtualBox\` | Not on `PATH`; use full path |
| Java/JDK | Microsoft JDK 21.0.13.21 | Too new for building Android 9 platform; fine for some modern app tooling |
| Git | `C:\Program Files\Git\cmd\git.exe` | Windows Git |
| Python | 3.12 (Windows), plus WSL Ubuntu | AOSP 9 scripts may expect older Python |
| WSL2 | Ubuntu installed; kernel 6.18.58.1 | Has `unsquashfs`, `debugfs`, `dumpe2fs`, `file` |
| PowerShell storage cmdlets | Available | Used for read-only ISO mount |

### 5.2 Missing or not on PATH

| Missing item | Needed for |
|---|---|
| `repo` | Android source sync |
| `adb` / `fastboot` (Android SDK platform-tools) | Install/debug app on VM/device |
| Android SDK + build-tools API 28+ | App prototype |
| Android Studio / Gradle | App development (Studio optional but helpful) |
| OpenJDK **8** | Building Android-x86 9 / AOSP 9; JDK 21 is not suitable |
| `make`, `gcc`, `g++`, `clang`, `ninja`, `cmake`, `libssl-dev`, `zlib`, `ncurses`, `mtools`, `squashfs-tools`, `syslinux-utils`, `libxml2-utils`, `flex`, `bison`, `gperf` | Platform build in Linux/WSL |
| `xorriso` or `mkisofs` | ISO remastering, if ever chosen |
| 7-Zip / `isoinfo` | Convenient ISO inspection; not required because PowerShell/WSL worked |
| `gh` | Optional issue/release automation |
| Signed release keys | Final OS signing; must be generated and protected later |

No installation is proposed in this report.

---

## 6. Estimated storage and RAM requirements

Current host storage:

| Drive | Free |
|---|---:|
| C: | 19.6 GB |
| D: | 146.7 GB |
| F: | 160.4 GB |

Current host memory: 12.0 GB total; VirtualBox reports only ~3.2 GB available.

| Activity | Storage | RAM | Notes |
|---|---:|---:|---|
| Test VM from existing ISO | 16–32 GB | 2–3 GB | 2 vCPU; dynamic VDI |
| App-only prototype | 15–25 GB | 8 GB | SDK, Gradle cache, JDK, project |
| Android-x86 9 source tree + build | 70–100 GB | 16 GB minimum, 32 GB recommended | Source ~25–35 GB, ccache ~10–20 GB, `out/` ~20 GB, snapshots/backups |
| Offline voice/NLU models | 1–5 GB | varies | Depends on ASR/TTS engine and language coverage |
| Final signed ISO + artifacts | 2–10 GB per release | — | ISO, checksums, logs, docs |

**Assessment:** D: or F: has enough disk space for a source tree, but **RAM is the bottleneck**. A full local platform build is not realistic with ~3.2 GB available and Hyper-V overhead. Use D:/F: for any future source work, not C:.

---

## 7. Is a separate Android source tree necessary?

**Yes for the real OS deliverable.**  
**No for the first app prototype.**

A separate source tree is required to:

- make DAYMATE the default launcher/home experience;
- add privileged/system apps and permissions;
- modify framework resources, Settings, SystemUI, boot animation, and default configurations;
- remove `test-keys` and produce signed release builds;
- disable development defaults such as `ro.debuggable=1` and default ADB;
- produce a genuinely rebuilt ISO rather than a renamed Android-x86 ISO.

The existing ISO should be preserved as a reference and test artifact. Future source work should use the Android-x86 `pie-x86` branch for compatibility with this ISO, or a newer branch such as `r-x86` for the product track.

Source reference from the Android-x86 project:

```text
repo init -u http://scm.osdn.net/gitroot/android-x86/manifest -b pie-x86
repo sync --no-tags --no-clone-bundle
source build/envsetup.sh
lunch android_x86_64-userdebug
m -jX iso_img
```

This is documentation only; nothing was fetched or run.

---

## 8. Will remote compilation be necessary?

**For platform/OS builds: likely yes on the current machine.**

Reasons:

- 12 GB physical RAM, only ~3.2 GB reported available.
- 2 physical cores / 4 logical processors.
- Hyper-V/VBS active.
- AOSP 9 builds are memory-hungry; `m -j4` with 16–32 GB RAM is normal.

**Options after approval:**

1. Remote Linux build host (recommended): Ubuntu 18.04/20.04, 32 GB RAM, 100–150 GB SSD, OpenJDK 8, full Android-x86 toolchain.
2. Local upgrade: more RAM, disable VBS/Hyper-V, build on D: or F:.
3. App-only local builds in WSL: feasible; no remote build needed for Phase 1.

No remote service, cloud VM, or large download has been selected or started.

---

## 9. Step-by-step development and testing roadmap

All steps below require your review and explicit approval before execution.

### Phase 0 — Approve the plan *(current gate)*

- Choose prototype base: existing Android-x86 9.0-r2.
- Choose product base: stay on 9 with security exception, or approve a newer Android-x86/AOSP base later.
- Decide Hyper-V/VBS strategy for VirtualBox.
- Choose build location: D: or F:.
- Decide local vs remote platform build.

### Phase 1 — Baseline VM validation *(no ISO modification)*

- Create a new VM using the profile in section 4.
- Attach the existing ISO read-only.
- Boot Live mode, then verify:
  - display, input, audio, network, storage, time zone;
  - `adb connect` over network;
  - installation path into a separate VDI;
  - snapshot restore.
- Record logs and screenshots. Keep the ISO unchanged.

### Phase 2 — App-level prototype *(explicitly an app, not an OS)*

- Create a modular Android project targeting API 28+.
- Implement:
  - large microphone button and clean accessible home UI;
  - Hindi, English, Hinglish string resources;
  - ASR/TTS adapter interfaces with testable mock implementations first;
  - intent router with clarification and confirmation states;
  - app-launch and safe everyday-action allow-list;
  - reminders/tasks with local SQLite/Room;
  - privacy settings and local data controls.
- Install via `adb` on the VM and test.

### Phase 3 — Accessibility hardening

- Large text and high-contrast modes.
- Screen-reader/focus-order testing with TalkBack or equivalent.
- Captions/visual feedback for voice errors.
- Accessibility Scanner/manual checklist.
- Verify no critical action is voice-only without confirmation.

### Phase 4 — Source-level integration

- Obtain/choose the Android-x86 source branch only after approval.
- Add DAYMATE apps to `packages/apps/`.
- Configure default launcher, boot receiver, permissions, and settings.
- Add resource overlays for large text/high contrast defaults.
- Replace development defaults for release: signing keys, `user/release`, disable default ADB/debug properties.
- Build `iso_img` for `android_x86_64`.

### Phase 5 — Voice and privacy validation

- Offline/local model evaluation where practical.
- Command fixture suite: Hindi, English, Hinglish, unclear input, sensitive action, offline mode.
- Latency and accuracy measurements.
- Data retention audit: what is stored locally, what is sent off-device, and how the user can delete it.

### Phase 6 — Release testing

- Fresh VM boot from the custom ISO.
- Install-to-disk test.
- Snapshot-based regression matrix.
- Security review: no `test-keys`, no `ro.debuggable=1`, no unnecessary network access.
- Final checksum and documentation package.

---

## 10. Expected final deliverables and formats

Only after the above phases and approvals:

| Deliverable | Format |
|---|---|
| DAYMATE OS image | `DAYMATE-OS-<version>-x86_64.iso`, hybrid BIOS/UEFI, SHA-256 checksummed |
| Source repository | Git repo with manifest/patches and versioned history |
| System apps | `DaymateLauncher.apk`, `DaymateVoiceService.apk`, etc., with source under `packages/apps/` |
| Build scripts | Shell scripts / Makefile targets wrapping `repo`, `lunch`, `m iso_img` |
| VM test template | `.vbox` file or `VBoxManage` creation script; documented settings |
| Documentation | `ARCHITECTURE.md`, `BUILD.md`, `INSTALL.md`, `TEST_REPORT.md`, `PRIVACY.md`, `RELEASE_NOTES.md` |
| Test artifacts | Logs, screenshots, command test fixtures, accessibility checklist results |
| Signing material | Release keys stored securely, never committed to the repo |
| Checksums/releases | `SHA256SUMS`, signed release notes/tags |

The final ISO must be a rebuilt Android-x86-based image containing DAYMATE components. It must **not** be the existing ISO renamed or cosmetically relabelled.

---

## Final audit conclusion

The provided ISO is a genuine **Android-x86 9.0-r2 x86_64** image with a Linux **4.19.110** kernel, hybrid ISOLINUX/GRUB boot, and a complete AOSP 9GMS-based system. It is an excellent **reference and prototype target**, and its source branch is publicly available. It is **not** a secure modern production base because it is `userdebug`, `test-keys`, has a 2018 security patch level, and uses an old GMS stack.

Recommended next action: approve this report and choose the prototype/product track. No further action will be taken until you approve.

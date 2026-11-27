# x86_64 PC Feasibility Analysis

**Phase:** Phase 0 — feasibility study only  
**Date:** 2026-11-27  
**Status:** Static analysis. No VM was created, no ISO was booted, and no hardware test was run.

## 1. Verdict

A DAYMATE Android 16 x86_64 PC OS is technically feasible as an engineering program, but it is not a simple rebuild of an existing image.

Feasibility breakdown:

| Area | Assessment |
|---|---|
| Android 16 source availability | Confirmed |
| AOSP x86_64 framework/product support | Confirmed |
| AOSP PC ISO output | Not confirmed; official AOSP does not provide this as a normal product target |
| Android-x86 PC ISO reference | Confirmed for older branches, latest documented branch Android 11 |
| Android 16 PC ISO path | Requires port/adaptation work |
| Kernel baseline | Android 16 uses `android16-6.12` GKI family |
| Generic PC hardware support | Must be engineered and tested; not inherited from emulator images |
| Virtual-machine test feasibility | Likely, but runtime validation requires approval |
| Local full build feasibility | Poor on a resource-constrained coordination host |
| Overall | Feasible with major platform work and a build strategy decision |

## 2. Environment context

A local environment was used for read-only analysis only. Exact host hardware, operating-system build, installed tool versions, free-space figures, hypervisor configuration, and named virtual machines are intentionally omitted from this public document.

No virtual machine was created, changed, started, or stopped during the inspection.

## 3. Build resource assessment

A full AOSP build typically needs far more RAM and CPU than a lightweight planning host comfortably provides. Build-host sizing therefore follows official AOSP guidance rather than the original inspection environment.

Likely requirements:

| Activity | Storage | RAM |
|---|---:|---:|
| Test VM | 16–32 GB | 2–3 GB |
| App prototype | 15–25 GB | 8 GB |
| Android 16 platform source + build | 70–120 GB | 16 GB minimum, 32 GB recommended |
| Voice models | 1–5 GB | varies |

Conclusion:

- D: or F: has enough storage.
- Local RAM/CPU are inadequate for a comfortable full AOSP build.
- A remote build host or hardware upgrade should be considered before Phase 1 source sync/build.
- Do not start a large build blindly.

## 4. AOSP x86_64 target vs PC OS

AOSP has x86_64 targets, including generic x86_64 products and Cuttlefish virtual devices. These are useful for:

- framework validation;
- app compatibility;
- Android API 36 testing;
- build bootstrapping;
- system service development.

They are not equivalent to a PC OS distribution because they generally rely on:

- a virtual device boot path;
- emulator/virtual-device HALs;
- kernel configurations tailored to virtual hardware;
- no installer ISO;
- no generic PC UEFI/GRUB installation flow;
- no full physical PC driver matrix.

DAYMATE must treat Cuttlefish/generic x86_64 as a development baseline, then add a separate PC target and boot path.

## 5. Android-x86 as reference

Android-x86 provides the closest documented x86 PC model:

- product: `android_x86_64`;
- build target: `iso_img`;
- kernel config: `android-x86_64_defconfig`;
- output ISO;
- hybrid ISO supporting USB writing;
- install-to-disk flow;
- data stored in ext4 directory, data.img, or separate DATA partition.

Official source: <https://www.android-x86.org/source.html>

But official Android-x86 documentation reviewed in Phase 0 lists branches only up to Android 11 (`r-x86`). Therefore Android 16 requires a port or an alternative maintained base, subject to approval.

## 6. Boot chain requirements

A bootable DAYMATE PC ISO needs the following chain:

```text
Firmware: BIOS or UEFI
   |
Bootloader: ISOLINUX/SYSLINUX for BIOS, GRUB2 for UEFI
   |
Kernel: x86_64 bzImage + initramfs
   |
Android initramfs/init: mount system, data, vendor, set boot params
   |
Android system: framework, HALs, Zygote, SurfaceFlinger
   |
DAYMATE shell and services
```

### BIOS

ISOLINUX/SYSLINUX path is useful for legacy compatibility.

### UEFI

GRUB2 with `BOOTx64.EFI` is required for modern UEFI systems. Secure Boot needs a clear policy. Do not generate signing keys or certificates without explicit approval.

### Hybrid ISO

Android-x86 demonstrates that one ISO can support both CD/DVD boot and direct USB image writing. This is a useful target pattern for DAYMATE.

### Verified boot

Android Verified Boot depends on a bootloader and partition layout that can enforce it. A generic PC GRUB/ISO path may not provide the same guarantees as a phone bootloader. The DAYMATE boot strategy must be explicitly designed and tested. Do not claim verified boot until implemented and verified.

## 7. Kernel requirements

Baseline kernel family:

```text
android16-6.12
```

Needed x86_64 kernel areas:

| Subsystem | Requirement |
|---|---|
| Architecture | x86_64 `bzImage`, GKI-compatible build |
| CPU/ACPI | modern Intel/AMD PC support |
| PCI/PCIe | device enumeration |
| Storage | SATA, NVMe, USB storage, loop devices |
| Filesystems | ext4, squashfs, tmpfs, overlayfs where used |
| USB | keyboard, mouse, storage, hubs |
| Input | evdev, HID, touchscreen, touchpad |
| Graphics | DRM/KMS, framebuffer/VESA fallback, modesetting |
| Audio | ALSA, USB audio, Intel HD Audio where applicable |
| Networking | Ethernet, Wi-Fi, firmware loading |
| Power | suspend/resume, battery/AC where relevant |
| Security | SELinux, audit, namespaces, seccomp as required by Android |

The Android GKI split separates the generic kernel image from vendor modules. Physical PC hardware may need vendor modules and firmware that are not present in virtual-device targets.

## 8. Graphics and display

DAYMATE needs a desktop-like Android shell, so graphics validation is critical.

Required:

- SurfaceFlinger on x86_64;
- DRM/KMS or a stable virtual GPU path;
- hardware acceleration where available;
- VESA/fallback mode for difficult hardware;
- multiple resolutions and densities;
- external monitors if supported;
- touch and pointer input coordination.

A controlled virtual-machine starting profile for later, after approval:

| Setting | Recommendation |
|---|---|
| Firmware | BIOS first; UEFI only if needed |
| Graphics | Stable virtual GPU initially |
| 3D acceleration | Off initially |
| RAM | Sufficient for the selected test profile; to be approved |
| CPUs | Sufficient for the selected test profile; to be approved |

Hypervisor behavior must be validated in the approved test environment before relying on virtual-machine results. No runtime test has been performed.

## 9. Audio

Required for a voice-first OS:

- microphone capture;
- speaker playback;
- low-latency capture path where possible;
- Android AudioFlinger/AudioPolicyService integration;
- audio HAL for the target hardware class;
- USB audio support;
- headset handling;
- clear user-visible mic state.

In a VM, Intel HD Audio or USB audio should be tested. On physical PCs, audio compatibility varies widely and must be documented per hardware target.

## 10. Input

DAYMATE must support:

- keyboard;
- mouse/trackpad;
- touchscreen;
- stylus where supported;
- accessibility switches where supported by Android.

Kernel and Android input HAL paths must correctly report:

- key events;
- pointer events;
- multi-touch;
- touchpad gestures;
- device hotplug.

## 11. Storage and install

A PC installer must support:

- bootable live session;
- install to internal disk;
- separate user data storage;
- updates without losing user data;
- recovery path;
- rollback strategy where possible;
- safe handling of existing operating systems.

Do not modify the existing Android 9 ISO. It remains a reference only.

## 12. Compatibility strategy

Phase 1 should not attempt to support every PC at once.

Recommended hardware classes:

1. Approved virtual machine — controlled, repeatable baseline.
2. Common Intel x86_64 laptop/desktop with standard AHCI/NVMe and USB — broad class.
3. Touchscreen tablet/convertible — adaptive interface validation.
4. Specific user-approved physical machine — only after VM stability.

Each hardware class needs:

- boot result;
- display result;
- audio result;
- Wi-Fi/Ethernet result;
- touch/keyboard/mouse result;
- suspend/resume result;
- installer result;
- known limitations.

## 13. Blockers and risks

| Blocker / risk | Severity | Plan |
|---|---|---|
| No official Android 16 x86 PC ISO base | High | Port Android-x86-style PC integration to AOSP 16 |
| Build host capacity insufficient | High | Approved capable Linux build host; local or remote options considered |
| Hypervisor/VM runtime behavior | Medium | Validate only in the approved test environment; no host hypervisor changes |
| PC driver/firmware coverage | High | Narrow initial hardware compatibility list |
| Secure Boot/signing | High | Approval required before any keys/certificates |
| Verified boot on PC path | High | Define and test distinct PC boot integrity strategy |
| GMS absence | Medium | AOSP-first design; avoid dependency on Google services |
| ISO claims without testing | High | No ISO claim until generated, booted, and installed in a test environment |

## 14. Feasibility conclusion

The platform target is feasible, but the correct plan is staged:

1. build and boot an unmodified Android 16 x86_64 baseline in a VM;
2. validate framework, graphics, input, audio, and storage;
3. port or adapt a PC ISO boot/install path;
4. integrate DAYMATE product components;
5. test offline and voice behavior;
6. only then claim a bootable DAYMATE OS ISO.

Phase 0 provides no boot evidence. All runtime compatibility remains unverified.

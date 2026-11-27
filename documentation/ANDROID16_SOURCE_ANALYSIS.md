# Android 16 AOSP Source Analysis

**Phase:** Phase 0 — source research only  
**Date:** 2026-11-27  
**Status:** No AOSP source tree was downloaded. No build was started.

## 1. Purpose

This report identifies the official Android 16 AOSP baseline, verifies the exact manifest revision, reviews official build guidance, and separates AOSP virtual-device targets from a real x86_64 PC operating system target.

## 2. Research method

Direct web research was used against official Android/AOSP pages and Gitiles repositories. The web search integration returned HTTP 402 during this phase, so direct official URLs were used instead.

No large repositories, SDK packages, source trees, or binaries were downloaded into the project.

## 3. Confirmed Android 16 baseline

Official Android build-number information confirms:

| Item | Value |
|---|---|
| Platform | Android 16 |
| API level | 36 |
| Stable release tag selected for analysis | `android-16.0.0_r4` |
| Build ID | `BP4A.251205.006` |
| Security patch level | `2025-12-05` |
| Manifest default revision | `refs/tags/android-16.0.0_r4` |
| Superproject revision | `android-16.0.0_r4` |

Official source: <https://source.android.com/docs/setup/reference/build-numbers>

Important distinction:

- Android16 is API level 36.
- Android16 QPR2 is API level 36.1.
- Android17 is API level 37.

The DAYMATE requirement is API 36, so Phase 0 uses the stable Android 16 tag rather than QPR2 or Android 17. Do not silently substitute a different release.

## 4. Manifest verification

Fetched official manifest:

```text
https://android.googlesource.com/platform/manifest/+/android-16.0.0_r4/default.xml?format=TEXT
```

Verified details from the decoded manifest:

```xml
<default revision="refs/tags/android-16.0.0_r4"
         remote="aosp"
         sync-j="4" />

<superproject name="platform/superproject"
              remote="aosp"
              revision="android-16.0.0_r4" />
```

Relevant x86_64-related projects observed in the manifest include:

```text
device/generic/x86_64
kernel/prebuilts/6.1/x86_64
kernel/prebuilts/6.6/x86_64
kernel/prebuilts/6.12/x86_64
kernel/prebuilts/mainline/x86_64
trusty/device/x86/generic-x86_64
```

This confirms that AOSP has x86_64 device support and x86_64 kernel prebuilts. It does **not** confirm that AOSP produces a bootable PC installer ISO.

## 5. AOSP build flow

Official build guidance:

```bash
source build/envsetup.sh
lunch <target>
m
```

The official page gives an example:

```bash
lunch aosp_cf_x86_64_only_phone-aosp_current-userdebug
```

Official sources:

- <https://source.android.com/docs/setup/build/building>
- <https://source.android.com/docs/setup/build/running>

Output location:

```text
$OUT_DIR
```

or, when not overridden:

```text
out/target/product/<target>/
```

These commands are documented for future use only. They were not executed.

## 6. Available x86_64 product configuration evidence

The official `frameworks/base` or build product data was checked via AOSP build product makefiles. The Android 16 `platform/build/target/product/AndroidProducts.mk` includes x86_64 product makefiles such as:

```text
aosp_x86_64.mk
aosp_64bitonly_x86_64.mk
generic_system_x86_64.mk
mainline_system_x86_64.mk
module_x86_64.mk
module_x86_64only.mk
```

It also lists common lunch choices including:

```text
aosp_x86_64-trunk_staging-eng
```

The exact lunch choice list must be reconfirmed after the approved source tag is synced. For the stable `android-16.0.0_r4` tag, the available variants may differ from tip-of-tree examples in current documentation.

## 7. Emulator and Cuttlefish targets are not PC ISOs

Official Cuttlefish documentation states that Cuttlefish is a configurable virtual Android device that runs locally on x86 and ARM64 Linux hosts and remotely in cloud environments. It is used for framework fidelity, CTS, CI, and custom platform testing.

Official source: <https://source.android.com/docs/devices/cuttlefish>

Key conclusion:

- `aosp_cf_x86_64_*` targets are virtual Android devices.
- They are useful for validating framework and system changes.
- They do not provide a generic PC installer, UEFI boot path, disk installer, or bootable ISO.
- A physical PC target requires device/product/kernel/bootloader/HAL work beyond a Cuttlefish build.

This distinction is mandatory for DAYMATE. An emulator image must never be presented as the final PC operating system.

## 8. Kernel baseline

Android 16 GKI release documentation identifies the Android 16 common kernel series as:

```text
android16-6.12
```

Official sources:

- <https://source.android.com/docs/core/architecture/kernel/gki-release-builds>
- <https://source.android.com/docs/core/architecture/kernel/gki-android16-6_12-release-builds>

Official kernel build guidance states:

- recent kernels use `repo init -u https://android.googlesource.com/kernel/manifest -b BRANCH`;
- Android 13+ supports Bazel/Kleaf;
- `build/build.sh` is not supported on Android 14 and above;
- x86_64 GKI boot images can be built with `bzImage` and `common/build.config.gki.x86_64`;
- virtual-device x86_64 modules are available for Cuttlefish/emulator-style use.

Official source: <https://source.android.com/docs/setup/build/building-kernels>

Important conclusion:

```text
android16-6.12 GKI + virtual-device x86_64 modules != generic PC hardware support
```

A DAYMATE PC kernel will need hardware enablement for the supported PC class: storage, USB, networking, graphics, audio, input, firmware loading, and power management. This must be validated with real hardware tests before compatibility claims.

## 9. Android-x86 reference baseline

The official Android-x86 source page documents branches up to:

```text
r-x86 — based on Android 11.0
q-x86 — based on Android 10.0
pie-x86 — based on Android 9.0 Pie QPR2
```

Official source: <https://www.android-x86.org/source.html>

Documented Android-x86 build flow:

```bash
repo init -u http://scm.osdn.net/gitroot/android-x86/manifest -b $branch
repo sync --no-tags --no-clone-bundle
source build/envsetup.sh
lunch android_x86_64-userdebug
m -jX iso_img
```

Documented output:

```text
out/target/product/$TARGET_PRODUCT/$TARGET_PRODUCT.iso
```

Android-x86 documents `android_x86_64` as the universal 64-bit x86 PC target and `iso_img` as the ISO generation target. This is highly relevant as a reference implementation for a PC ISO build path.

However, the official Android-x86 documentation reviewed in Phase 0 does not show an Android 16 branch. Therefore:

- Android-x86 is a reference for x86 PC integration and ISO assembly;
- it is not a drop-in Android 16 source baseline;
- DAYMATE must either port the needed x86 PC/ISO changes to Android 16 or select another approved Android 16 x86 path.

## 10. Source selection recommendation

Recommended baseline for Phase 1, pending approval:

```text
AOSP tag: android-16.0.0_r4
API: 36
Build ID: BP4A.251205.006
Kernel family: android16-6.12
Initial validation target: AOSP x86_64 / Cuttlefish x86_64 in VM
PC ISO path: port/adapt an x86 PC ISO target using Android-x86 as reference
```

Do not start with Android 9 or Android 17.

## 11. Branch/tag policy

1. Record the exact manifest URL, tag, revision, and manifest file hash after source sync.
2. Keep DAYMATE patches in a separate overlay repository or patch series.
3. Do not mix Android 16 stable API 36 with Android 16 QPR2 API 36.1 unless the user approves a product requirement change.
4. Do not silently update to a newer tag between builds.
5. Every release must record AOSP tag, kernel tag, DAYMATE patch revisions, and build date.

## 12. Licensing overview

Official AOSP licensing guidance states Apache 2.0 is the preferred AOSP license and that the majority of Android software is Apache 2.0. Exceptions exist. Linux kernel patches are under GPLv2 with system exceptions.

Official source: <https://source.android.com/docs/setup/about/licenses>

A full third-party license report is in `DEPENDENCY_AND_LICENSE_REPORT.md`.

## 13. Unresolved source decisions requiring approval

1. Approve `android-16.0.0_r4` as the exact source tag, or select another API 36 Android 16 tag.
2. Approve the initial baseline target: AOSP `aosp_x86_64` and/or Cuttlefish `aosp_cf_x86_64_*`.
3. Approve whether the PC ISO work will be a DAYMATE port of Android-x86-style changes to Android 16.
4. Approve build location, preferably D: or F:, not C:.
5. Approve local vs remote build strategy after considering host resource limits.
6. Approve exact downloads when Phase 1 begins.

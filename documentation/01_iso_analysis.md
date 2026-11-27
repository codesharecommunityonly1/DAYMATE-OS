# 01 — Android ISO Analysis

**Status:** Complete, read-only inspection.  
**Date:** 2026-11-27  
**ISO:** `D:\prototype\DAYMATE OS\android-x86_64-9.0-r2.iso`

## Scope and safety

The ISO was inspected with read-only methods and temporary analysis copies that were removed. The original ISO was not modified, renamed, overwritten, or booted. It is currently detached.

| Property | Value |
|---|---|
| File size | 965,738,496 bytes (~921 MiB) |
| SHA-256 | `F7EB8FC56F29AD5432335DC054183ACF086C539F3990F0B6E9FF58BD6DF4604E` |
| Last modified | 2026-06-04T21:18:31+05:30 |
| Attached to Windows | No |

## Distribution identification

| Item | Finding |
|---|---|
| Distribution | **Android-x86 9.0-r2** |
| Upstream base | AOSP Android 9 “Pie”, API 28 |
| Build ID | `PI` |
| Product / device | `android_x86_64` / `x86_64` |
| Fingerprint | `Android-x86/android_x86_64/x86_64:9/PI/lh03251128:userdebug/test-keys` |
| Build date | 2020-03-25 |
| Security patch | **2018-08-05** |
| Build type | `userdebug`, signed with `test-keys` |

Evidence includes `.disk/info` = `Android-x86`, ISOLINUX menu title `Android-x86 Live & Installation CD 9.0-r2`, `scripts/00-ver` = `VER=9.0-r2`, and `system/build.prop`.

## Architecture

| Item | Finding |
|---|---|
| Primary ABI | `x86_64` |
| Supported ABIs | `x86_64, x86, armeabi-v7a, armeabi` |
| 32-bit ABI | `x86, armeabi-v7a, armeabi` |
| Zygote | `zygote64_32` |
| Native bridge | ARM-on-x86 bridge configured (`libnb.so`, `enable_nativebridge`) |
| Treble | `ro.treble.enabled=false` — framework/vendor coupling |

## Kernel

| Item | Finding |
|---|---|
| Version string | `4.19.110-android-x86_64-g066cc1d` |
| Build tag | `(lh@android-x86) #1 SMP PREEMPT Wed Mar 25 11:32:46 CST 2020` |
| Kernel file | `/kernel`, 7,511,040 bytes, includes EFI stub |

## Boot method

The image is a **hybrid ISO**:

- **BIOS:** ISOLINUX/SYSLINUX with `vesamenu.c32`.
- **UEFI:** GRUB2 with `BOOTx64.EFI`, `grubx64.efi`, and `bootia32.efi`.

 BIOS menu entries include Live, Debug, Installation, Vulkan (experimental), No Setup Wizard, VESA, Auto Install, Auto Update, and Boot from local drive.

Typical live boot parameters:

```text
kernel /kernel
append initrd=/initrd.img root=/dev/ram0 quiet SRC= DATA=
```

Installation uses `INSTALL=1`; debug uses `DEBUG=2`; safe display mode uses `nomodeset vga=ask`.

## ISO contents

| File | Size | Purpose |
|---|---:|---|
| `kernel` | 7.5 MB | Linux kernel |
| `initrd.img` | 1.36 MB | gzip cpio early boot ramdisk: BusyBox, ntfs-3g, install/mount scripts |
| `ramdisk.img` | 1.91 MB | Android ramdisk: `init`, `fstab.android_x86_64`, zygote configs, SELinux files |
| `install.img` | 3.52 MB | Installer payload |
| `system.sfs` | 942.7 MB | SquashFS 4.0 gzip image containing `system.img` |
| `isolinux/`, `efi/`, `boot/grub/` | — | Boot loaders and menus |

`system.sfs` contains one file, `system.img` (2,537,553,920 bytes), an ext filesystem labeled `system`, inode count 155040, filesystem state clean.

## System components observed

Core and UI: `SystemUI`, `Settings`, `Launcher3QuickStep`, `SetupWizard`, `Taskbar`.

Google: `GmsCore`, `GmsCoreSetup`, `GoogleServicesFramework`, `Velvet` (Google Search/Assistant host), `Phonesky` (Play Store), `GoogleLoginService`, `Gmail2`, `Chrome`, `WebViewGoogle`.

Media and utility: `Camera2`, `Gallery2`, `Eleven`, `DeskClock`, `Calendar`, `ExactCalculator`, `NotePad`, `PrintSpooler`, `DocumentsUI`.

Connectivity: `Dialer`, `MmsService`, `TeleService`, `Bluetooth`, `BluetoothMidiService`, `CarrierConfig`.

Input: `LatinIME`, `UserDictionaryProvider`.

Developer/diagnostic: `Development`, `Traceur`, `TermOnePlus`, `CtsShimPrebuilt`, `CtsShimPrivPrebuilt`.

Notable properties:

```text
ro.build.version.release=9
ro.build.version.sdk=28
ro.build.version.security_patch=2018-08-05
ro.build.type=userdebug
ro.build.tags=test-keys
ro.secure=1
ro.debuggable=1
persist.sys.usb.config=adb
ro.setupwizard.mode=ENABLED
ro.com.google.gmsversion=9.0_r1
ro.treble.enabled=false
```

## Source availability

Public source exists. Android-x86 documents branch `pie-x86` as based on Android 9 Pie QPR2. The documented sync/build flow is:

```text
repo init -u http://scm.osdn.net/gitroot/android-x86/manifest -b pie-x86
repo sync --no-tags --no-clone-bundle
source build/envsetup.sh
lunch android_x86_64-userdebug
m -jX iso_img
```

No source was downloaded during this inspection.

## Can the ISO be modified safely?

Only on a **copy**, with a backup and a reproducible rebuild process. Direct binary remastering of `system.sfs` is possible but fragile: it requires SquashFS tools, correct bootloader handling, and preservation of the hybrid ISO structure. It is not the recommended primary path.

Recommended: preserve this ISO as immutable reference and build DAYMATE from the Android-x86 source tree. Do not rename this ISO and present it as DAYMATE OS.

## Suitability verdict

**Conditionally suitable for prototyping and reference testing.**  
**Not suitable as a secure final production base** because it is Android 9 with a 2018 security patch level, `userdebug`, `test-keys`, default ADB, old GMS, and no Treble separation.

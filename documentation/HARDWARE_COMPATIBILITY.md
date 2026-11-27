# Hardware compatibility report

**Status:** INVESTIGATION ONLY; no target hardware or VM was tested.

## Development host

| Component | Observed | Implication |
|---|---|---|
| OS | Windows 11 Pro Education N, build 26300 | Not a supported AOSP build host |
| CPU | Intel i3-1005G1, 2 cores / 4 threads | Below practical AOSP build parallelism |
| RAM | about 12.58 GB installed | Below Google's 64 GB guidance |
| Free disk on D: | about 146.61 GB | Below approximately 400 GB guidance |
| KVM | absent | Cuttlefish cannot run here |
| repo / adb / fastboot | absent | No AOSP sync or device flashing |

## Target hardware support matrix (unverified)

| Subsystem | Planned path | Verification status |
|---|---|---|
| x86_64 CPU / memory | AOSP x86_64 Cuttlefish baseline first | NOT VERIFIED |
| UEFI | Generic x86_64 UEFI path must be researched and built | NOT VERIFIED |
| Storage / NVMe / SATA | Kernel and installer drivers required | NOT VERIFIED |
| USB | Kernel host/device stack required | NOT VERIFIED |
| Keyboard / mouse | Android input stack on x86_64 | NOT VERIFIED |
| Display / GPU | Kernel modesetting and userspace graphics stack required | NOT VERIFIED |
| Audio | HAL/driver mapping required | NOT VERIFIED |
| Wi-Fi / Ethernet | Firmware and HAL availability required | NOT VERIFIED |
| Bluetooth | HAL and firmware availability required | NOT VERIFIED |
| Touchscreen | HID/input stack required | NOT VERIFIED |
| External displays | Android 16 multi-display support required | NOT VERIFIED |
| Suspend/resume | Kernel and platform firmware support required | NOT VERIFIED |

No proprietary firmware is included. Before adding firmware, verify its licence and redistribution terms.

Next hardware task: on an approved Linux/KVM host, boot unmodified Cuttlefish `aosp_cf_x86_64_only_phone` from `android-16.0.0_r4` and record kernel logs, input, display and audio results.

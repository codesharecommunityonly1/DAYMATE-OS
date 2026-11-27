# Boot boundary

This repository contains no UEFI binary, bootloader, GRUB configuration,
initramfs, boot image or ISO. The Android 9 ISO at the workspace root is
immutable reference material.

Physical-PC boot is not approved in Phase 1. Cuttlefish x86_64 validation must
be established first on an authorized Linux/KVM host. See
`../documentation/INTEGRATION_BOUNDARIES.md`.

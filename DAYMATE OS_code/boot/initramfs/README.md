# Initramfs integration contract

No initramfs or ramdisk image is present. When the PC boot path is approved,
this directory may hold reproducible generation inputs, never opaque binaries.

Security requirements: no permissive SELinux, no `test-keys`, no hidden network
clients, and no automatic mounting or modification of the immutable Android 9
ISO.

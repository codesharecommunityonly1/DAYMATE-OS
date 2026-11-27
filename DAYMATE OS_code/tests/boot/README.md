# Boot tests

No boot image or bootloader exists locally, so no boot test was executed. Boot-configuration validation is covered by `KernelCommandLine` and `BootConfiguration` Kotlin models through `tools/verify_system.py`.

Required future tests on approved hardware:

1. UEFI firmware entry boots the DAYMATE image.
2. Kernel command line remains SELinux enforcing.
3. Android init reaches the DAYMATE shell.
4. Recovery entry works.
5. Boot logs and timing are archived.

GATE 7 remains BLOCKED until these run.

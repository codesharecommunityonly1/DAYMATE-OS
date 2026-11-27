# ISO build guide (reproducible procedure, not executed here)

This guide is prepared for an approved Linux x86_64 build host with at least 64 GB RAM, about 400 GB free disk space, `repo`, JDK, Clang, and KVM for testing. Nothing in this repository currently builds an ISO.

## Preconditions

1. Verify host:
   ```bash
   python3 "DAYMATE OS_code/build/scripts/host_readiness.py"
   ```
   Proceed only when `full_build_ready` is true and the host is explicitly approved.
2. Initialise Android 16 AOSP at the frozen tag:
   ```bash
   repo init -u https://android.googlesource.com/platform/manifest -b refs/tags/android-16.0.0_r4
   repo sync -c -j<approved_jobs>
   ```
   This download is **not authorised on the current host** and was not performed.
3. Copy or symlink validated DAYMATE modules into the checkout at approved paths; do not place fake framework APIs in this workspace.
4. Add `daymate_x86_64` product files only inside the checkout, derived from `aosp_cf_x86_64_only_phone`.

## Build stages

```bash
source build/envsetup.sh
lunch daymate_x86_64-aosp_current-userdebug
m nothing                  # validate Soong/product graph first
m -j<approved_jobs>        # device images
m bootimage recoveryimage  # boot/recovery artifacts
```

Then, and only after the image layout is proven for x86_64 UEFI:

1. Validate `IsoBuildPlan` inputs: kernel, ramdisk, system, vendor, EFI and installer artifacts with real SHA-256 digests.
2. Build a UEFI-capable boot layout. Do **not** rename `system.img` to `.iso`.
3. Package a genuine ISO with an approved bootloader and installer.
4. Generate `DAYMATE-OS-x86_64.iso.sha256`.
5. Boot in a disposable VM; never install onto the development machine.
6. Run the installer against a disposable virtual disk only.

## Safety rules

- No automatic partitioning or formatting.
- Explicit confirmation before destructive steps.
- No test signing keys in release images.
- SELinux remains enforcing.
- Preserve Android verified boot where supported.
- Record exact commands, logs, digests and test results.

## Current status

`release/` does not exist and no ISO was generated. GATE 9 remains BLOCKED.

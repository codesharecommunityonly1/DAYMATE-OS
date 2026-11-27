# 03 — Missing Dependencies and Environment Gaps

**Status:** Environment inspection complete; nothing installed or downloaded.  
**Date:** 2026-11-27

## Currently available

| Tool | Version / location | Notes |
|---|---|---|
| VirtualBox | 7.2.22r175245 at `C:\Program Files\Oracle\VirtualBox\` | Installed, not on PATH |
| Java | Microsoft JDK 21.0.13.21 | Too new for Android 9 platform builds |
| Git | `C:\Program Files\Git\cmd\git.exe` | Windows Git |
| Python | Windows Python 3.12 + WSL Python | AOSP 9 scripts may need older Python |
| WSL2 Ubuntu | Kernel 6.18.58.1 | `unsquashfs`, `debugfs`, `dumpe2fs`, `file` available |
| PowerShell storage cmdlets | Present | Used for read-only ISO mount |
| 7-Zip / isoinfo | Missing | Not required; PowerShell + WSL were sufficient |

## Missing from PATH or absent

| Missing dependency | Needed for | Priority |
|---|---|---|
| `repo` | Android source sync | Platform build |
| `adb` / `fastboot` | Install/debug on VM or device | Prototype |
| Android SDK platform-tools + API 28 build-tools | App prototype | Prototype |
| Android Studio / Gradle | App project build | Prototype (Studio optional) |
| OpenJDK 8 | Android-x86 9 / AOSP 9 platform build | Platform build |
| `make`, `gcc`, `g++`, `clang`, `ninja`, `cmake` | Native/platform build | Platform build |
| `flex`, `bison`, `gperf`, `libxml2-utils`, `xsltproc` | AOSP build tools | Platform build |
| `zlib1g-dev`, `libssl-dev`, `ncurses`, `mtools`, `squashfs-tools`, `syslinux-utils` | AOSP / ISO generation | Platform build |
| `ccache` | Faster rebuilds | Platform build |
| `xorriso` or `mkisofs` | ISO remastering, if chosen | Conditional |
| `gh` | Optional release automation | Optional |
| Signed release keys | Final OS signing | Release only — approval required |
| Offline Hindi/English ASR + TTS models | Voice-first local behavior | Phase 5 |

## Resource constraints

| Resource | Current value | Impact |
|---|---:|---|
| Host RAM total | ~12.0 GB | Below comfortable AOSP build range |
| VirtualBox available RAM | ~4.25 GB | Fine for a 2 GB VM, not for platform build |
| Physical cores | 2 | Slow builds |
| Free C: | 17.3 GB | Do not use for source/build |
| Free D: | 146.7 GB | Suitable for project source/build |
| Free F: | 160.4 GB | Suitable for project source/build |

Estimated needs:

| Activity | Storage | RAM |
|---|---:|---:|
| Test VM | 16–32 GB | 2–3 GB |
| App prototype | 15–25 GB | 8 GB |
| Platform source + build | 70–100 GB | 16 GB minimum, 32 GB recommended |
| Offline voice/NLU models | 1–5 GB | varies |

**Assessment:** D: or F: has enough disk space, but host RAM and CPU are insufficient for a full local AOSP platform build. Remote build or hardware upgrade is likely needed later.

## Download and install policy status

Permission is granted to search online and download necessary DAYMATE resources into the project directory, with the following constraints:

- Prefer official sites/repositories.
- Record source URL, version, purpose, and checksum if available.
- Avoid duplicate and unrelated downloads.
- Ask before system-wide installation.
- Ask before executing downloaded installers or untrusted scripts.
- Ask before exceptionally large downloads or paid resources.
- Work only inside the DAYMATE project directory.

No downloads have been performed in this continuation. Earlier online research was read-only, using the official Android-x86 source and VirtualBox documentation pages.

## Credentials and secrets

No private keys, SSH keys, API keys, tokens, passwords, signing keys, keystores, or certificates were generated, read, configured, uploaded, or registered.

When signing keys or any credential becomes necessary, the operation will stop, explain the purpose, storage location, and use, and wait for explicit approval.

## Recommended dependency staging

1. **No download needed now:** complete reports and wait for plan approval.
2. **After approval, prototype stage:** Android SDK platform-tools, build-tools API 28+, Gradle/JDK tooling compatible with the app module, placed inside the project directory where practical.
3. **After approval, platform stage:** Linux build environment, OpenJDK 8, AOSP/Android-x86 toolchain, source tree on D: or F:.
4. **Release stage only:** signing keys, generated only with explicit approval and stored outside committed source.

## Decision points before dependency work

- Approve target Android base: current Android 9 `pie-x86` or newer branch.
- Approve local vs remote platform build.
- Approve any system-wide installation or environment change.
- Approve creation of signing material when the release stage is reached.

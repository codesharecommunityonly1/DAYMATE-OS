# Dependency and License Report

**Phase:** Phase 0 — research only  
**Date:** 2026-11-27  
**Status:** No project resource was downloaded. No software was installed. No checksum can be recorded for an artifact that was not downloaded.

## 1. Purpose

This report records the expected dependency families, their sources, licenses, purposes, and approval requirements. It supports the permanent project rules:

- prefer official sources;
- record URL, version, purpose, and checksum;
- avoid unnecessary downloads;
- ask before unusually large downloads;
- ask before paid services;
- ask before system-wide installation;
- never execute untrusted scripts without approval;
- never generate or configure credentials/signing material without explicit approval.

## 2. Current environment summary

### Available

| Tool category | Status | Notes |
|---|---|---|
| Git | Available | Used for source/reference inspection where applicable |
| Python | Available | Used for light analysis |
| Shell/storage inspection tools | Available | Used for read-only ISO inspection |
| Virtualization tooling | Available | No virtual machine was created or modified during Phase 0 |

### Missing

| Tool | Needed for | Priority |
|---|---|---|
| `repo` | AOSP source sync | Phase 1 |
| `adb` / `fastboot` | Device/VM debugging | Phase 1+ |
| Android SDK platform-tools and API 36 build tools | App/platform integration | Phase 1+ |
| Gradle / Android Studio | App module builds | Optional/Phase 2 |
| OpenJDK version required by Android 16 AOSP | Platform build | Phase 1 |
| `make`, `clang`, `ninja`, `cmake` | Native/platform build | Phase 1 |
| `flex`, `bison`, `gperf`, `libxml2-utils`, `xsltproc` | AOSP build | Phase 1 |
| `mtools`, `squashfs-tools`, `syslinux-utils`, `xorriso`/`mkisofs` | ISO assembly | Phase 1A/8 |
| `ccache` | Faster rebuilds | Recommended |
| Voice engines/models | Phase 3 | Approval required |

## 3. Download log status

No artifacts were downloaded into the project workspace during Phase 0.

| Artifact | URL | Version | Purpose | Checksum | Status |
|---|---|---|---|---|---|
| AOSP source | `https://android.googlesource.com/platform/manifest` | `android-16.0.0_r4` | Platform source | N/A | Not downloaded |
| Android common kernel | `https://android.googlesource.com/kernel/manifest` | `android16-6.12` branch/tag TBD | Kernel source | N/A | Not downloaded |
| Android-x86 source | `https://www.android-x86.org/source.html` | Reference only | PC/ISO reference | N/A | Not downloaded |
| Voice models | Various | TBD | Offline voice | N/A | Not downloaded |
| Android SDK/platform tools | Official Android sources | TBD | Build/debug | N/A | Not downloaded |

When an artifact is downloaded later, record:

```text
date
artifact name
exact URL
version/tag
file size
SHA-256
purpose
license file URL
storage path inside project
approved by user
```

## 4. Platform dependencies

| Dependency | Source | License | Purpose | Risk / action |
|---|---|---|---|---|
| Android 16 AOSP | <https://source.android.com/> | Mostly Apache 2.0; exceptions exist | Base OS framework and apps | Verify per-project license headers after sync |
| AOSP build tools | Included in AOSP / prebuilts | Mixed; mostly Apache 2.0/BSD/MIT, some third-party | Build system | Maintain NOTICE/license aggregation |
| Linux kernel common | <https://android.googlesource.com/kernel/common> | GPL-2.0 with system exceptions | Kernel | Kernel source obligations must be preserved |
| Android GKI release artifacts | <https://source.android.com/docs/core/architecture/kernel/gki-release-builds> | Kernel licenses apply | Boot/kernel baseline | Verify exact tag and artifacts |
| Android-x86 source reference | <https://www.android-x86.org/source.html> | Per-repo verification required | x86 PC/ISO reference | Do not copy code without license review |
| Android SDK / platform tools | <https://developer.android.com/> | SDK license; platform-tools licenses vary | App/platform tooling | Do not install system-wide without approval |
| AndroidX / Jetpack Compose | <https://developer.android.com/jetpack> | Mostly Apache 2.0 | Adaptive UI, WorkManager, lifecycle | Verify artifact licenses |
| Perfetto | <https://perfetto.dev/docs/> | Apache 2.0 for code; docs CC BY 4.0 | Profiling/tracing | Use for measurement evidence |

Official AOSP license guidance: <https://source.android.com/docs/setup/about/licenses>

## 5. Voice engine candidates

Licenses below are based on official repository/LICENSE pages reviewed in Phase 0. Models must be checked separately.

| Dependency | Source | License | Purpose | Notes |
|---|---|---|---|---|
| openWakeWord | <https://github.com/dscripka/openWakeWord> | Apache 2.0 | Wake word | Android integration must be engineered |
| sherpa-onnx | <https://github.com/k2-fsa/sherpa-onnx> | Apache 2.0 | ASR, TTS, VAD, KWS, language ID | Per-model license verification required |
| Vosk API | <https://github.com/alphacep/vosk-api> | Apache 2.0 | Offline ASR | Engine license is Apache 2.0 |
| Vosk models | <https://alphacephei.com/vosk/models> | Varies by model; many Apache 2.0 | Offline ASR models | Avoid AGPL/NC models unless approved |
| Silero VAD | <https://github.com/snakers4/silero-vad> | MIT | Voice activity detection | Shortlisted |
| whisper.cpp | <https://github.com/ggml-org/whisper.cpp> | MIT | Optional ASR benchmark | Model license must be verified |
| eSpeak NG | <https://github.com/espeak-ng/espeak-ng> | GPL-3.0 | Compact TTS fallback | GPL obligations require review |
| Piper current | <https://github.com/OHF-Voice/piper1-gpl> | GPL-3.0; voice licenses vary | Neural TTS candidate | Legal review required |
| Wispr Flow | User's existing desktop setup | Proprietary/service-dependent | Development dictation only | Not an embeddable offline ASR engine; no config changes |

## 6. Fonts, assets, and UI libraries

| Dependency type | License rule |
|---|---|
| System fonts | Record source and license before bundling |
| Icon packs | Prefer Apache 2.0/MIT or project-created assets |
| Sound prompts | Record source and license; avoid unclear voice assets |
| Illustrations/screenshots | Must be project-created or licensed |
| Translations | If externally sourced, record contributor/license |

No external font, icon, sound, or image asset was downloaded in Phase 0.

## 7. Firmware and hardware support

| Dependency | Source | License | Notes |
|---|---|---|---|
| Linux firmware blobs | Per-device/vendor package | Varies by file | May be required for Wi-Fi, GPU, audio |
| Vendor HAL packages | Device/vendor specific | Varies | Avoid proprietary dependencies unless approved |
| GRUB2 | GNU project | GPL family | PC bootloader path; distribution obligations apply |
| syslinux/isolinux | Syslinux project | GPL family with exceptions | BIOS boot path reference |
| squashfs-tools | GPL | ISO filesystem creation | Build-host tool, not necessarily shipped |

Firmware and bootloader licenses must be reviewed before including any binary in a release ISO.

## 8. Signing, credentials, and secrets

No credential or signing material exists or was created in this phase.

The following require explicit approval before any action:

- release signing keys;
- test signing keys if they are to be retained;
- keystores;
- SSH keys;
- API keys;
- tokens;
- passwords;
- cloud credentials;
- certificates containing private keys;
- Secure Boot keys or certificates.

If signing is required later, the work stops and explains:

1. why the material is required;
2. where it will be stored;
3. who can access it;
4. how it will be used;
5. how it will be protected from accidental commit;
6. what happens if it is lost;
7. whether test and release material must be separate.

## 9. GMS and proprietary Google components

AOSP does not include Google Mobile Services. The existing Android 9 ISO contains old GMS components, but that ISO is reference only.

DAYMATE's offline-first architecture must not depend on GMS. Any decision to include proprietary Google components later requires separate legal and technical approval.

## 10. License compliance plan

Before release, create a license manifest containing:

- AOSP tag and source revisions;
- kernel tag and source revisions;
- all bundled third-party libraries;
- all bundled models and their licenses;
- all firmware blobs and their licenses;
- all fonts, sounds, and images;
- NOTICE files;
- source-offer obligations where applicable;
- GPL/LGPL/AGPL components and obligations.

Release gate:

```text
No component is bundled unless its license is identified and accepted.
```

## 11. Approval requirements

Before Phase 1:

- approve exact Android 16 tag;
- approve kernel tag/branch;
- approve download list and storage location;
- approve whether tool installation is project-local, WSL-local, or system-wide;
- approve large source sync;
- approve build host strategy.

Before including voice engines/models:

- approve benchmark candidates;
- approve model licenses;
- approve any non-Apache/non-MIT dependency such as GPL-3.0 TTS;
- approve model download size and storage.

Before release:

- approve signing material;
- approve verified boot / Secure Boot strategy;
- approve license manifest;
- approve final ISO claims only after testing.

## 12. Implementation-era register (2026-11-27)

This Phase 0 register is preserved unchanged. The current implementation-era
dependency and licence register is
`DAYMATE OS_code/documentation/DEPENDENCY_AND_LICENSE_REPORT.md`; it records the
toolchains actually used by the offline verifiers, the frozen AOSP baseline,
the authorised `build-your-own-x` reference commit, and the excluded Google
Play/GMS components. No APK, firmware, speech model, signing key or proprietary
package was added to the project.

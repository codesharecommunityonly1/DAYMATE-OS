# Dependency and licence report

| Component | Source | Version / commit | Licence | Local use | Notes |
|---|---|---|---|---|---|
| Kotlin standard library / compiler | Existing Gradle 8.9 distribution cache | 1.9.23 | Apache-2.0 | Compile and run local Kotlin verifiers | Already cached; no download |
| Java runtime | Microsoft JDK on PATH | 21.0.13 | GPL-2.0 with Classpath Exception | Run Kotlin compiler and tests | No install performed |
| Rust toolchain | Existing rustup installation | stable | Apache-2.0 / MIT | Preserved Rust core verification | No download |
| Python | Existing installation | 3.12 / reported 3.13 by `python3` shim | PSF-2.0 | Verifiers and host readiness report | No install performed |
| AOSP | Not downloaded | `android-16.0.0_r4` | Apache-2.0 and per-component licences | Planned only | Sync blocked by host gate |
| Android 6.12 kernel family | Not downloaded | `android16-6.12` | GPL-2.0 with exceptions | Planned only | Licence obligations must be preserved |
| Build Your Own X | Authorized shallow clone | `94e4be4…` | CC0 repository; linked tutorials may differ | Educational reference only | No code copied |
| F-Droid | Not integrated | TBD | GPL-3.0 for client (verify current metadata) | Evaluated for lawful open-source app store path | No APK downloaded |
| Google Play / GMS | Excluded | N/A | Proprietary, licence required | Optional future integration only | Do not bundle without approval |

No third-party source was copied into DAYMATE modules in this increment. No credentials, signing keys, certificates with private keys or access tokens were created. External APKs, firmware and speech models remain absent.

Before release, regenerate this report from the actual AOSP `vendor/` notices and all included app licences.

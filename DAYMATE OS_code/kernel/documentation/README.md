# Kernel documentation index

Authoritative references for future work:

- Android 16 GKI release builds: <https://source.android.com/docs/core/architecture/kernel/gki-release-builds>
- Android 16 6.12 GKI release builds: <https://source.android.com/docs/core/architecture/kernel/gki-android16-6_12-release-builds>
- Kernel manifest: <https://android.googlesource.com/kernel/manifest>

Local validation currently covers only config-fragment syntax and forbidden
security switches via `configuration/src/main/kotlin/.../KernelConfigPolicy.kt`.
It does not compile or boot a kernel.

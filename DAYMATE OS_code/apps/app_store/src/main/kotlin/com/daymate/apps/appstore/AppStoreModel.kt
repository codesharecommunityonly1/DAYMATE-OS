package com.daymate.apps.appstore

/** Repository metadata. No network fetch or APK installation happens here. */
data class StorePackage(
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val licence: String,
    val architectures: Set<String>,
    val signatureSha256: String,
) {
    init {
        require(packageName.matches(PACKAGE_PATTERN)) { "package name is malformed" }
        require(versionCode > 0L) { "version code must be positive" }
        require(signatureSha256.matches(HEX_64)) { "signature must be a SHA-256 hex digest" }
    }

    companion object {
        private val PACKAGE_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
        private val HEX_64 = Regex("^[0-9a-fA-F]{64}$")
    }
}

enum class InstallConsent {
    GRANTED,
    DENIED,
    NOT_REQUESTED,
}

data class InstallRequest(
    val pkg: StorePackage,
    val consent: InstallConsent,
    val architecture: String,
)

sealed class StoreDecision {
    data class Ready(val request: InstallRequest) : StoreDecision()
    data class Blocked(val reason: String) : StoreDecision()
}

object AppStorePolicy {
    fun evaluate(request: InstallRequest): StoreDecision = when {
        request.consent != InstallConsent.GRANTED -> StoreDecision.Blocked("user consent is required")
        request.architecture !in request.pkg.architectures ->
            StoreDecision.Blocked("package does not support ${request.architecture}")
        request.pkg.licence.isBlank() -> StoreDecision.Blocked("licence metadata is missing")
        else -> StoreDecision.Ready(request)
    }

    fun hasUpdate(installed: StorePackage, available: StorePackage): Boolean =
        installed.packageName == available.packageName && available.versionCode > installed.versionCode
}

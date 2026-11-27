package com.daymate.security.appsecurity

data class PackageCandidate(
    val packageName: String,
    val signatureSha256: String,
    val installerMetadataVerified: Boolean,
)

sealed class PackageVerificationResult {
    data class Trusted(val packageName: String) : PackageVerificationResult()
    data class Rejected(val reason: String) : PackageVerificationResult()
}

object PackageVerification {
    private val HEX_64 = Regex("^[0-9a-fA-F]{64}$")

    fun verify(candidate: PackageCandidate, trustedSignatures: Set<String>): PackageVerificationResult {
        if (!HEX_64.matches(candidate.signatureSha256)) {
            return PackageVerificationResult.Rejected("malformed signature digest")
        }
        if (candidate.signatureSha256.lowercase() !in trustedSignatures.map { it.lowercase() }) {
            return PackageVerificationResult.Rejected("untrusted signature")
        }
        if (!candidate.installerMetadataVerified) {
            return PackageVerificationResult.Rejected("installer metadata not verified")
        }
        return PackageVerificationResult.Trusted(candidate.packageName)
    }
}

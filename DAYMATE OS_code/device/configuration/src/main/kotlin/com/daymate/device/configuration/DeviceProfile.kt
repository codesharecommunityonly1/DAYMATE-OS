package com.daymate.device.configuration

/**
 * Platform-neutral description of the target device profile.
 *
 * This is not an AOSP product makefile. The authorized AOSP layer must map
 * these values to real product variables and manifests.
 */
data class DeviceProfile(
    val name: String,
    val architecture: String,
    val androidVersion: String,
    val apiLevel: Int,
    val securityPatchLevel: String,
    val verifiedBootRequired: Boolean,
) {
    init {
        require(name.matches(NAME_PATTERN)) { "device name is malformed" }
        require(architecture == "x86_64") { "only x86_64 is planned" }
        require(androidVersion == "16") { "frozen baseline is Android 16" }
        require(apiLevel == 36) { "frozen baseline is API 36" }
        require(securityPatchLevel.matches(SPL_PATTERN)) { "security patch level must be YYYY-MM-DD" }
    }

    companion object {
        private val NAME_PATTERN = Regex("^[a-z][a-z0-9_]{2,31}$")
        private val SPL_PATTERN = Regex("^\\d{4}-\\d{2}-\\d{2}$")

        val FROZEN_BASELINE = DeviceProfile(
            name = "daymate_x86_64",
            architecture = "x86_64",
            androidVersion = "16",
            apiLevel = 36,
            securityPatchLevel = "2025-12-05",
            verifiedBootRequired = true,
        )
    }
}

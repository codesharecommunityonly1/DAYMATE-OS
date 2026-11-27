package com.daymate.build.configuration

/** Frozen build inputs. This model validates intent before a Linux build starts. */
data class BuildConfiguration(
    val aospTag: String,
    val releaseConfig: String,
    val product: String,
    val buildVariant: String,
    val architecture: String,
) {
    init {
        require(aospTag == "android-16.0.0_r4") { "frozen AOSP tag changed" }
        require(releaseConfig == "aosp_current") { "unexpected release configuration" }
        require(product == "daymate_x86_64") { "unexpected product" }
        require(buildVariant in setOf("user", "userdebug", "eng")) { "invalid build variant" }
        require(architecture == "x86_64") { "only x86_64 is planned" }
    }

    fun lunchTarget(): String = "$product-$releaseConfig-$buildVariant"
}

object DaymateBuild {
    val RELEASE = BuildConfiguration(
        aospTag = "android-16.0.0_r4",
        releaseConfig = "aosp_current",
        product = "daymate_x86_64",
        buildVariant = "user",
        architecture = "x86_64",
    )
    val DEVELOPMENT = RELEASE.copy(buildVariant = "userdebug")
}

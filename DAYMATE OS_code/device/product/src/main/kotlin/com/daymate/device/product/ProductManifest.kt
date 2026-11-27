package com.daymate.device.product

/**
 * Reviewable product manifest model.
 *
 * This is not an AOSP product makefile. It describes the packages and
 * properties that a future authorized checkout must include and validate.
 */
data class ProductManifest(
    val name: String,
    val baseProduct: String,
    val packages: Set<String>,
    val properties: Map<String, String>,
) {
    init {
        require(name == "daymate_x86_64") { "custom product name must be daymate_x86_64" }
        require(baseProduct == "aosp_cf_x86_64_only_phone") { "frozen base product changed" }
        require(packages.isNotEmpty()) { "product must include packages" }
        require(properties.keys.none { it.contains("test_keys") }) { "test keys must not be configured" }
    }

    fun includes(name: String): Boolean = packages.contains(name)
}

object DaymateProductDefaults {
    val MANIFEST = ProductManifest(
        name = "daymate_x86_64",
        baseProduct = "aosp_cf_x86_64_only_phone",
        packages = setOf(
            "DaymateLauncher",
            "DaymateSystemUI",
            "DaymateSettings",
            "DaymateAssistant",
            "DaymateFiles",
            "DaymateStore",
        ),
        properties = mapOf(
            "ro.daymate.product" to "daymate_x86_64",
            "ro.daymate.offline_only" to "true",
        ),
    )
}

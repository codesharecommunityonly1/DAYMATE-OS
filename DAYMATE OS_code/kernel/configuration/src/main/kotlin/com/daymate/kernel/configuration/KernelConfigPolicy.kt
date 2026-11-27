package com.daymate.kernel.configuration

/**
 * Validation rules for future kernel configuration fragments.
 *
 * No kernel source or build artifact is present. These checks prevent an
 * integration from silently disabling security-relevant options.
 */
object KernelConfigPolicy {
    private val FORBIDDEN = setOf(
        "CONFIG_SECURITY_SELINUX_DISABLE",
        "CONFIG_SECURITY_SELINUX_DEVELOP",
    )

    fun validate(lines: List<String>): List<String> {
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val parts = line.split("=", limit = 2)
            if (parts.size != 2 || !parts[0].startsWith("CONFIG_")) {
                errors.add("line ${index + 1}: malformed config entry")
                return@forEachIndexed
            }
            if (parts[0] in FORBIDDEN && parts[1] == "y") {
                errors.add("line ${index + 1}: ${parts[0]} must not be enabled")
            }
        }
        return errors
    }
}

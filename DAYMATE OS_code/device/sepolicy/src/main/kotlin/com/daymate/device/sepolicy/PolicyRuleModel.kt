package com.daymate.device.sepolicy

/**
 * Validation model for future SELinux statements.
 *
 * This does not generate or compile SELinux policy. Real policy must be added
 * inside an authorized AOSP checkout and compiled with its toolchain.
 */
data class PolicyRule(
    val subjectDomain: String,
    val objectDomain: String,
    val permission: String,
)

object PolicyRuleModel {
    private val DOMAIN = Regex("^[a-z][a-z0-9_]{2,31}$")
    private val ALLOWED_PERMISSIONS = setOf("read", "write", "bind", "connect", "binder_call")

    fun validate(rule: PolicyRule): String? = when {
        !DOMAIN.matches(rule.subjectDomain) -> "malformed subject domain"
        !DOMAIN.matches(rule.objectDomain) -> "malformed object domain"
        rule.permission !in ALLOWED_PERMISSIONS -> "unsupported permission: ${rule.permission}"
        rule.subjectDomain == rule.objectDomain && rule.permission == "binder_call" -> "self binder call is not allowed"
        else -> null
    }

    fun rejectsPermissive(statement: String): Boolean =
        statement.contains("permissive", ignoreCase = true) ||
            statement.contains("enforcing=0", ignoreCase = true)
}

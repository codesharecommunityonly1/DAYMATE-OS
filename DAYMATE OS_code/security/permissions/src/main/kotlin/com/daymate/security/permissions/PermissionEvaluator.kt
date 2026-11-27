package com.daymate.security.permissions

enum class PermissionProtection {
    NORMAL,
    DANGEROUS,
    SIGNATURE,
}

data class PermissionRequest(
    val permissionId: String,
    val protection: PermissionProtection,
    val granted: Boolean,
    val userConsented: Boolean,
)

sealed class PermissionDecision {
    data class Allowed(val reason: String) : PermissionDecision()
    data class Denied(val reason: String) : PermissionDecision()
}

object PermissionEvaluator {
    fun evaluate(request: PermissionRequest): PermissionDecision = when {
        request.protection == PermissionProtection.SIGNATURE ->
            PermissionDecision.Denied("signature permission requires platform signing")
        request.protection == PermissionProtection.DANGEROUS && !request.userConsented ->
            PermissionDecision.Denied("dangerous permission requires user consent")
        !request.granted -> PermissionDecision.Denied("permission is not granted")
        else -> PermissionDecision.Allowed("${request.permissionId} granted")
    }
}

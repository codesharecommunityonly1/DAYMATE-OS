package com.daymate.core

enum class ValidationCode {
    EMPTY_REQUEST_ID,
    UNSUPPORTED_ACTION,
    PARAMETER_TYPE_MISMATCH,
    MISSING_PARAMETER,
    INVALID_PARAMETER_VALUE,
    MISSING_PERMISSION,
    UNSUPPORTED_LANGUAGE,
    DISALLOWED_REQUESTER,
    INVALID_STATE,
}

data class ValidationIssue(
    val code: ValidationCode,
    val safeMessage: String,
)

/** Proof that a specific typed action passed validation. Dispatch requires it. */
data class ValidationReceipt(
    val requestId: String,
    val actionTypeId: String,
    val issuedAtMillis: Long = 0L,
    val receiptId: String = "",
    val issuerId: String = "",
    val expiresAtMillis: Long = issuedAtMillis + DEFAULT_RECEIPT_MAX_AGE_MILLIS,
)

sealed class ValidationResult {
    data class Valid(val receipt: ValidationReceipt) : ValidationResult()
    data class Invalid(val issues: List<ValidationIssue>) : ValidationResult()
}

/** Explicit local policy. Missing entries are denials, never implicit grants. */
data class CorePolicy(
    val allowedPackages: Set<String> = setOf(
        "com.daymate.notes",
        "com.daymate.tasks",
        "com.daymate.files",
    ),
    val allowedRequesterTypes: Set<RequesterType> = setOf(
        RequesterType.VOICE,
        RequesterType.TOUCH,
        RequesterType.SYSTEM,
    ),
    val allowedLanguageTags: Set<String> = setOf("en", "en-IN", "hi", "hi-IN"),
    val maxTextLength: Int = 1000,
    val minReminderMinutes: Int = 1,
    val maxReminderMinutes: Int = 1440,
    val confirmationTimeoutMillis: Long = 30_000L,
    val confirmationRequiredRisks: Set<ActionRisk> = setOf(ActionRisk.HIGH),
    val confirmationRequesterTypes: Set<RequesterType> = setOf(
        RequesterType.TOUCH,
        RequesterType.SYSTEM,
    ),
    val dangerousCategories: Set<ActionCategory> = setOf(ActionCategory.SYSTEM),
) {
    init {
        require(allowedPackages.isNotEmpty()) { "allowedPackages must not be empty" }
        require(allowedRequesterTypes.isNotEmpty()) { "allowedRequesterTypes must not be empty" }
        require(allowedLanguageTags.isNotEmpty()) { "allowedLanguageTags must not be empty" }
        require(confirmationRequesterTypes.isNotEmpty()) { "confirmationRequesterTypes must not be empty" }
        require(maxTextLength > 0) { "maxTextLength must be positive" }
        require(minReminderMinutes > 0) { "minReminderMinutes must be positive" }
        require(maxReminderMinutes >= minReminderMinutes) {
            "maxReminderMinutes must be at least minReminderMinutes"
        }
        require(confirmationTimeoutMillis > 0) { "confirmationTimeoutMillis must be positive" }
    }

    companion object {
        val DEFAULT: CorePolicy = CorePolicy()
    }
}

/**
 * Boundary for a platform-provided permission check.
 *
 * This does not grant Android permissions. It reports what an already
 * authenticated requester may do, so the core remains testable offline.
 */
interface CapabilityProvider {
    fun grants(requester: Requester, capability: Capability): Boolean
}

object ActionValidator {
    private val PACKAGE_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
    private val TOKEN_PATTERN = Regex("^[A-Za-z0-9_-]{6,64}$")

    fun validate(
        action: DaymateAction,
        registry: ActionRegistry,
        policy: CorePolicy,
        capabilities: CapabilityProvider,
        nowMillis: Long,
        receiptAuthority: ValidationReceiptAuthority,
    ): ValidationResult {
        val definition = registry.find(action.typeId)
            ?: return ValidationResult.Invalid(
                listOf(ValidationIssue(ValidationCode.UNSUPPORTED_ACTION, "action type is not registered")),
            )
        return validate(action, definition, policy, capabilities, nowMillis, receiptAuthority)
    }

    fun validate(
        action: DaymateAction,
        definition: ActionDefinition,
        policy: CorePolicy,
        capabilities: CapabilityProvider,
        nowMillis: Long,
        receiptAuthority: ValidationReceiptAuthority,
    ): ValidationResult {
        val issues = mutableListOf<ValidationIssue>()

        if (action.requestId.isBlank()) {
            issues += issue(ValidationCode.EMPTY_REQUEST_ID, "request id must not be blank")
        }
        if (action.requester.type !in policy.allowedRequesterTypes) {
            issues += issue(ValidationCode.DISALLOWED_REQUESTER, "requester type is not allowed")
        }
        if (action.languageTag !in policy.allowedLanguageTags) {
            issues += issue(ValidationCode.UNSUPPORTED_LANGUAGE, "language tag is not supported")
        }
        if (action.category != definition.category) {
            issues += issue(ValidationCode.INVALID_STATE, "action category does not match its definition")
        }
        if (!definition.parameterKind.matches(action.parameters)) {
            issues += issue(ValidationCode.PARAMETER_TYPE_MISMATCH, "parameter type does not match action type")
        }

        validateParameters(action.parameters, policy, issues)

        val missingPermissions = definition.requiredPermissions.filterNot {
            capabilities.grants(action.requester, it.capability)
        }
        if (missingPermissions.isNotEmpty()) {
            issues += issue(ValidationCode.MISSING_PERMISSION, "required capability is not granted")
        }

        return if (issues.isEmpty()) {
            ValidationResult.Valid(receiptAuthority.issue(action, nowMillis))
        } else {
            ValidationResult.Invalid(issues)
        }
    }

    private fun validateParameters(
        parameters: ActionParameters,
        policy: CorePolicy,
        issues: MutableList<ValidationIssue>,
    ) {
        when (parameters) {
            is OpenAppParameters -> {
                if (!PACKAGE_PATTERN.matches(parameters.packageName)) {
                    issues += issue(ValidationCode.INVALID_PARAMETER_VALUE, "package name is malformed")
                } else if (parameters.packageName !in policy.allowedPackages) {
                    issues += issue(ValidationCode.INVALID_PARAMETER_VALUE, "package name is not allow-listed")
                }
            }

            is CreateNoteParameters -> validateTextPair(
                first = parameters.title,
                second = parameters.body,
                policy = policy,
                issues = issues,
                emptyMessage = "note title and body must not be blank",
                longMessage = "note content exceeds the policy limit",
            )

            is SetReminderParameters -> {
                if (parameters.text.isBlank()) {
                    issues += issue(ValidationCode.MISSING_PARAMETER, "reminder text must not be blank")
                } else if (parameters.text.length > policy.maxTextLength) {
                    issues += issue(ValidationCode.INVALID_PARAMETER_VALUE, "reminder text exceeds the policy limit")
                }
                if (parameters.delayMinutes !in policy.minReminderMinutes..policy.maxReminderMinutes) {
                    issues += issue(ValidationCode.INVALID_PARAMETER_VALUE, "reminder delay is outside the allowed range")
                }
            }

            is MediaControlParameters -> Unit

            is AccessibilityParameters -> Unit

            is SpeakParameters -> {
                if (parameters.text.isBlank()) {
                    issues += issue(ValidationCode.MISSING_PARAMETER, "speech text must not be blank")
                } else if (parameters.text.length > policy.maxTextLength) {
                    issues += issue(ValidationCode.INVALID_PARAMETER_VALUE, "speech text exceeds the policy limit")
                }
            }

            is SettingsNavigationParameters -> Unit

            is CancelParameters -> {
                if (!TOKEN_PATTERN.matches(parameters.token)) {
                    issues += issue(ValidationCode.INVALID_PARAMETER_VALUE, "confirmation token is malformed")
                }
            }

            is SystemSettingParameters -> Unit
        }
    }

    private fun validateTextPair(
        first: String,
        second: String,
        policy: CorePolicy,
        issues: MutableList<ValidationIssue>,
        emptyMessage: String,
        longMessage: String,
    ) {
        if (first.isBlank() || second.isBlank()) {
            issues += issue(ValidationCode.MISSING_PARAMETER, emptyMessage)
        } else if (first.length > policy.maxTextLength || second.length > policy.maxTextLength) {
            issues += issue(ValidationCode.INVALID_PARAMETER_VALUE, longMessage)
        }
    }

    private fun issue(code: ValidationCode, safeMessage: String): ValidationIssue =
        ValidationIssue(code, safeMessage)
}

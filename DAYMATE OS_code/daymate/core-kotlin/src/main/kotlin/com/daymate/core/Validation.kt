package com.daymate.reference.core

enum class ValidationCode {
    EMPTY_IDEMPOTENCY_KEY,
    DISALLOWED_REQUESTER,
    UNSUPPORTED_LANGUAGE,
    EMPTY_PAYLOAD,
    TEXT_TOO_LONG,
    DISALLOWED_PACKAGE,
    INVALID_REMINDER_DELAY,
    INVALID_CANCELLATION_TOKEN,
}

data class ValidationIssue(val code: ValidationCode, val message: String)

sealed class ValidationResult {
    object Valid : ValidationResult()
    data class Invalid(val issues: List<ValidationIssue>) : ValidationResult()
}

object ActionValidator {
    private val PACKAGE_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
    private val TOKEN_PATTERN = Regex("^[A-Za-z0-9_-]{6,64}$")

    fun validate(request: ActionRequest, policy: DaymatePolicy): ValidationResult {
        val issues = mutableListOf<ValidationIssue>()

        if (request.idempotencyKey.isBlank()) {
            issues += ValidationIssue(ValidationCode.EMPTY_IDEMPOTENCY_KEY, "idempotencyKey must not be blank")
        }
        if (request.requester.type !in policy.allowedRequesterTypes) {
            issues += ValidationIssue(ValidationCode.DISALLOWED_REQUESTER, "requester type is not allowed")
        }
        if (request.languageTag !in policy.allowedLanguageTags) {
            issues += ValidationIssue(ValidationCode.UNSUPPORTED_LANGUAGE, "language tag is not supported")
        }

        when (val action = request.action) {
            is OpenAppAction -> {
                if (!PACKAGE_PATTERN.matches(action.packageName)) {
                    issues += ValidationIssue(ValidationCode.DISALLOWED_PACKAGE, "package name is malformed")
                } else if (action.packageName !in policy.allowedPackages) {
                    issues += ValidationIssue(ValidationCode.DISALLOWED_PACKAGE, "package name is not allow-listed")
                }
            }

            is CreateNoteAction -> {
                if (action.title.isBlank() || action.body.isBlank()) {
                    issues += ValidationIssue(ValidationCode.EMPTY_PAYLOAD, "note title and body must not be blank")
                } else if (action.title.length > policy.maxTextLength || action.body.length > policy.maxTextLength) {
                    issues += ValidationIssue(ValidationCode.TEXT_TOO_LONG, "note content exceeds policy limit")
                }
            }

            is SetReminderAction -> {
                if (action.text.isBlank()) {
                    issues += ValidationIssue(ValidationCode.EMPTY_PAYLOAD, "reminder text must not be blank")
                } else if (action.text.length > policy.maxTextLength) {
                    issues += ValidationIssue(ValidationCode.TEXT_TOO_LONG, "reminder text exceeds policy limit")
                }
                if (action.delayMinutes !in policy.minReminderMinutes..policy.maxReminderMinutes) {
                    issues += ValidationIssue(
                        ValidationCode.INVALID_REMINDER_DELAY,
                        "reminder delay is outside the allowed range",
                    )
                }
            }

            is MediaControlAction -> Unit

            is AccessibilityAction -> Unit

            is SpeakAction -> {
                if (action.text.isBlank()) {
                    issues += ValidationIssue(ValidationCode.EMPTY_PAYLOAD, "speech text must not be blank")
                } else if (action.text.length > policy.maxTextLength) {
                    issues += ValidationIssue(ValidationCode.TEXT_TOO_LONG, "speech text exceeds policy limit")
                }
            }

            is CancelAction -> {
                if (!TOKEN_PATTERN.matches(action.token)) {
                    issues += ValidationIssue(
                        ValidationCode.INVALID_CANCELLATION_TOKEN,
                        "cancellation token is malformed",
                    )
                }
            }
        }

        return if (issues.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(issues)
    }

    fun requiredCapabilities(action: Action): Set<Capability> = when (action) {
        is OpenAppAction -> setOf(Capability.OPEN_APP)
        is CreateNoteAction -> setOf(Capability.WRITE_NOTES)
        is SetReminderAction -> setOf(Capability.WRITE_TASKS)
        is MediaControlAction -> setOf(Capability.CONTROL_MEDIA)
        is AccessibilityAction -> setOf(Capability.CHANGE_ACCESSIBILITY)
        is SpeakAction -> setOf(Capability.SPEAK)
        is CancelAction -> emptySet()
    }

    fun requiresConfirmation(action: Action, policy: DaymatePolicy): Boolean =
        action.category in policy.confirmationRequiredCategories

    fun confirmationPrompt(action: Action): String = when (action) {
        is OpenAppAction -> "Allow DAYMATE to open an approved application?"
        is CreateNoteAction -> "Allow DAYMATE to create a note?"
        is SetReminderAction -> "Allow DAYMATE to set a reminder?"
        is MediaControlAction -> "Allow DAYMATE to control media?"
        is AccessibilityAction -> "Allow DAYMATE to change ${action.setting.id}?"
        is SpeakAction -> "Allow DAYMATE to speak?"
        is CancelAction -> "Allow DAYMATE to cancel the pending action?"
    }
}

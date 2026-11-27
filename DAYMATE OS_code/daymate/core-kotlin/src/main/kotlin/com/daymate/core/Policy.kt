package com.daymate.reference.core

private val DEFAULT_ALLOWED_PACKAGES = setOf(
    "com.daymate.notes",
    "com.daymate.tasks",
    "com.daymate.files",
)

private val DEFAULT_LANGUAGE_TAGS = setOf("en", "en-IN", "hi", "hi-IN")

/**
 * Explicit allow-list policy. Missing entries are denials, never implicit grants.
 */
data class DaymatePolicy(
    val allowedPackages: Set<String> = DEFAULT_ALLOWED_PACKAGES,
    val allowedRequesterTypes: Set<RequesterType> = setOf(
        RequesterType.VOICE,
        RequesterType.TOUCH,
        RequesterType.SYSTEM,
    ),
    val allowedLanguageTags: Set<String> = DEFAULT_LANGUAGE_TAGS,
    val maxTextLength: Int = 1000,
    val minReminderMinutes: Int = 1,
    val maxReminderMinutes: Int = 1440,
    val confirmationTimeoutMillis: Long = 30_000L,
    val confirmationRequiredCategories: Set<ActionCategory> = setOf(ActionCategory.ACCESSIBILITY),
    val confirmationRequesterTypes: Set<RequesterType> = setOf(
        RequesterType.TOUCH,
        RequesterType.SYSTEM,
    ),
) {
    init {
        require(allowedPackages.isNotEmpty()) { "allowedPackages must not be empty" }
        require(allowedRequesterTypes.isNotEmpty()) { "allowedRequesterTypes must not be empty" }
        require(allowedLanguageTags.isNotEmpty()) { "allowedLanguageTags must not be empty" }
        require(confirmationRequesterTypes.isNotEmpty()) { "confirmationRequesterTypes must not be empty" }
        require(maxTextLength > 0) { "maxTextLength must be positive" }
        require(minReminderMinutes > 0) { "minReminderMinutes must be positive" }
        require(maxReminderMinutes >= minReminderMinutes) { "maxReminderMinutes must be at least minReminderMinutes" }
        require(confirmationTimeoutMillis > 0) { "confirmationTimeoutMillis must be positive" }
    }

    companion object {
        val DEFAULT: DaymatePolicy = DaymatePolicy()
    }
}

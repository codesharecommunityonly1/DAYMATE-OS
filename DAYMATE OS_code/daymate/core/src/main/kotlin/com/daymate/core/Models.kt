package com.daymate.core

/**
 * Typed value objects for the Phase 1 DAYMATE Core.
 *
 * These models deliberately contain no command string, shell text, dynamic
 * class name or arbitrary key/value map. An action can only be one of the
 * parameter types declared below, and a future platform layer must map each
 * type to explicit, permission-checked Android APIs.
 */

enum class ActionCategory(val id: String) {
    NAVIGATION("navigation"),
    NOTES("notes"),
    TASKS("tasks"),
    MEDIA("media"),
    ACCESSIBILITY("accessibility"),
    SPEECH("speech"),
    SAFETY("safety"),
    SYSTEM("system"),
}

enum class ActionRisk(val rank: Int) {
    LOW(0),
    MODERATE(1),
    HIGH(2),
    DANGEROUS(3),
}

enum class Capability(val id: String) {
    LAUNCH_APP("launch_app"),
    WRITE_NOTES("write_notes"),
    WRITE_TASKS("write_tasks"),
    CONTROL_MEDIA("control_media"),
    NAVIGATE_SETTINGS("navigate_settings"),
    CHANGE_ACCESSIBILITY("change_accessibility"),
    SPEAK("speak"),
    CHANGE_SYSTEM_SETTING("change_system_setting"),
}

data class PermissionRequirement(
    val capability: Capability,
    val rationale: String,
)

enum class RequesterType(val id: String) {
    VOICE("voice"),
    TOUCH("touch"),
    SYSTEM("system"),
    TEST("test"),
}

data class Requester(
    val id: String,
    val type: RequesterType,
) {
    init {
        require(id.isNotBlank()) { "requester id must not be blank" }
    }
}

sealed interface ActionParameters

data class OpenAppParameters(val packageName: String) : ActionParameters

data class CreateNoteParameters(val title: String, val body: String) : ActionParameters

data class SetReminderParameters(
    val text: String,
    val delayMinutes: Int,
) : ActionParameters

enum class MediaCommand {
    PLAY,
    PAUSE,
    NEXT,
    PREVIOUS,
}

data class MediaControlParameters(val command: MediaCommand) : ActionParameters

enum class AccessibilitySetting {
    LARGE_TEXT,
    HIGH_CONTRAST,
    SCREEN_READER,
    REDUCE_MOTION,
}

data class AccessibilityParameters(
    val setting: AccessibilitySetting,
    val enabled: Boolean,
) : ActionParameters

data class SpeakParameters(val text: String) : ActionParameters

data class CancelParameters(val token: String) : ActionParameters

enum class SystemSetting {
    AIRPLANE_MODE,
    LOCATION,
    BLUETOOTH,
}

data class SystemSettingParameters(
    val setting: SystemSetting,
    val enabled: Boolean,
) : ActionParameters

/** Safe settings destinations. Mutation of system settings is not represented here. */
enum class SettingsDestination {
    NETWORK,
    DISPLAY,
    SOUND,
    LANGUAGE_INPUT,
    ACCESSIBILITY,
    PRIVACY,
    SECURITY,
    APPLICATIONS,
    STORAGE,
    SYSTEM_UPDATE,
    ABOUT,
    VOICE_ASSISTANT,
}

data class SettingsNavigationParameters(
    val destination: SettingsDestination,
) : ActionParameters

/** A typed action request. [requestId] is the idempotency and status key. */
data class DaymateAction(
    val requestId: String,
    val typeId: String,
    val category: ActionCategory,
    val parameters: ActionParameters,
    val requester: Requester,
    val languageTag: String,
    val createdAtMillis: Long,
)

/** Non-secret correlation value for an explicit user confirmation. */
data class UserConfirmation(
    val token: String,
    val actionRequestId: String,
    val actionType: String,
    val prompt: String,
    val createdAtMillis: Long,
    val expiresAtMillis: Long,
)

data class ConfirmationResponse(
    val token: String,
    val approved: Boolean,
    val requester: Requester,
)

enum class ConfirmationState {
    NONE,
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    EXPIRED,
}

enum class ActionStatus {
    CREATED,
    VALIDATED,
    AWAITING_CONFIRMATION,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    REJECTED,
    EXPIRED,
}

enum class ActionErrorCode {
    VALIDATION_FAILED,
    UNSUPPORTED_ACTION,
    DANGEROUS_ACTION_REJECTED,
    INVALID_CONFIRMATION,
    EXPIRED_CONFIRMATION,
    INVALID_CONFIRMER,
    NO_HANDLER,
    HANDLER_ERROR,
    DUPLICATE_DISPATCH,
    VALIDATION_MISMATCH,
    INVALID_RECEIPT,
}

/** Payload-free error. The message is safe to display or record. */
data class ActionError(
    val code: ActionErrorCode,
    val safeMessage: String,
)

data class ActionResult(
    val requestId: String,
    val actionTypeId: String,
    val status: ActionStatus,
    val completedAtMillis: Long? = null,
    val error: ActionError? = null,
    val receipt: ValidationReceipt? = null,
)

/** Local, in-memory execution data passed to a registered handler. */
data class ExecutionContext(
    val sessionId: String,
    val requestId: String,
    val languageTag: String,
    val requester: Requester,
    val startedAtMillis: Long,
)

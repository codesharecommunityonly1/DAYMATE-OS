package com.daymate.reference.core

/**
 * Closed set of capabilities the DAYMATE core is allowed to reason about.
 *
 * These are internal capability identifiers, not Android permissions. A future
 * platform layer must map them to real Android APIs and permissions explicitly.
 */
enum class ActionCategory(val id: String) {
    NAVIGATION("navigation"),
    NOTES("notes"),
    TASKS("tasks"),
    MEDIA("media"),
    ACCESSIBILITY("accessibility"),
    SPEECH("speech"),
    SAFETY("safety"),
}

enum class MediaCommand(val id: String) {
    PLAY("play"),
    PAUSE("pause"),
    NEXT("next"),
    PREVIOUS("previous"),
}

enum class AccessibilitySetting(val id: String) {
    LARGE_TEXT("large_text"),
    HIGH_CONTRAST("high_contrast"),
    SCREEN_READER("screen_reader"),
}

enum class RequesterType(val id: String) {
    VOICE("voice"),
    TOUCH("touch"),
    SYSTEM("system"),
    TEST("test"),
}

data class Requester(val id: String, val type: RequesterType)

/** Sealed action model. There is deliberately no arbitrary command or shell action. */
sealed interface Action {
    val category: ActionCategory
    val typeId: String
}

data class OpenAppAction(val packageName: String) : Action {
    override val category: ActionCategory = ActionCategory.NAVIGATION
    override val typeId: String = "open_app"
}

data class CreateNoteAction(val title: String, val body: String) : Action {
    override val category: ActionCategory = ActionCategory.NOTES
    override val typeId: String = "create_note"
}

data class SetReminderAction(val text: String, val delayMinutes: Int) : Action {
    override val category: ActionCategory = ActionCategory.TASKS
    override val typeId: String = "set_reminder"
}

data class MediaControlAction(val command: MediaCommand) : Action {
    override val category: ActionCategory = ActionCategory.MEDIA
    override val typeId: String = "media_control"
}

data class AccessibilityAction(val setting: AccessibilitySetting, val enabled: Boolean) : Action {
    override val category: ActionCategory = ActionCategory.ACCESSIBILITY
    override val typeId: String = "accessibility_change"
}

data class SpeakAction(val text: String) : Action {
    override val category: ActionCategory = ActionCategory.SPEECH
    override val typeId: String = "speak"
}

data class CancelAction(val token: String) : Action {
    override val category: ActionCategory = ActionCategory.SAFETY
    override val typeId: String = "cancel"
}

/**
 * A command submitted to the core. [languageTag] is intentionally restricted by
 * policy to supported Hindi/English tags; Hinglish evaluation is a separate task.
 */
data class ActionRequest(
    val action: Action,
    val requester: Requester,
    val languageTag: String,
    val idempotencyKey: String,
)

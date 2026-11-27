package com.daymate.core

object DaymateActionTypes {
    const val OPEN_APP = "open_app"
    const val CREATE_NOTE = "create_note"
    const val SET_REMINDER = "set_reminder"
    const val MEDIA_CONTROL = "media_control"
    const val ACCESSIBILITY_CHANGE = "accessibility_change"
    const val SPEAK = "speak"
    const val NAVIGATE_SETTINGS = "navigate_settings"
    const val CANCEL = "cancel"
    const val SET_SYSTEM_SETTING = "set_system_setting"
}

/** Structural kind used to reject a typed action whose parameters do not match its id. */
enum class ParameterKind {
    OPEN_APP,
    CREATE_NOTE,
    SET_REMINDER,
    MEDIA_CONTROL,
    ACCESSIBILITY,
    SPEAK,
    SETTINGS_NAVIGATION,
    CANCEL,
    SYSTEM_SETTING,;

    fun matches(parameters: ActionParameters): Boolean = when (this) {
        OPEN_APP -> parameters is OpenAppParameters
        CREATE_NOTE -> parameters is CreateNoteParameters
        SET_REMINDER -> parameters is SetReminderParameters
        MEDIA_CONTROL -> parameters is MediaControlParameters
        ACCESSIBILITY -> parameters is AccessibilityParameters
        SPEAK -> parameters is SpeakParameters
        SETTINGS_NAVIGATION -> parameters is SettingsNavigationParameters
        CANCEL -> parameters is CancelParameters
        SYSTEM_SETTING -> parameters is SystemSettingParameters
    }
}

data class ActionDefinition(
    val typeId: String,
    val category: ActionCategory,
    val risk: ActionRisk,
    val parameterKind: ParameterKind,
    val requiredPermissions: Set<PermissionRequirement>,
    val description: String,
) {
    init {
        require(typeId.isNotBlank()) { "action type id must not be blank" }
        require(description.isNotBlank()) { "action description must not be blank" }
    }
}

class DuplicateActionRegistrationException(typeId: String) :
    IllegalArgumentException("action '$typeId' is already registered")

class UnknownActionException(typeId: String) :
    IllegalArgumentException("action '$typeId' is not registered")

/** In-memory allow-list of action identifiers and their capability metadata. */
class ActionRegistry {
    private val definitions = LinkedHashMap<String, ActionDefinition>()

    fun register(definition: ActionDefinition): ActionDefinition {
        if (definitions.containsKey(definition.typeId)) {
            throw DuplicateActionRegistrationException(definition.typeId)
        }
        definitions[definition.typeId] = definition
        return definition
    }

    fun find(typeId: String): ActionDefinition? = definitions[typeId]

    fun requireDefinition(typeId: String): ActionDefinition =
        definitions[typeId] ?: throw UnknownActionException(typeId)

    fun all(): List<ActionDefinition> = definitions.values.toList()

    fun supportedTypeIds(): Set<String> = definitions.keys.toSet()

    fun size(): Int = definitions.size
}

/** Built-in Phase 1 action catalogue. No handler is supplied by this catalogue. */
object DefaultActionRegistry {
    fun create(): ActionRegistry {
        val registry = ActionRegistry()
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.OPEN_APP,
                category = ActionCategory.NAVIGATION,
                risk = ActionRisk.LOW,
                parameterKind = ParameterKind.OPEN_APP,
                requiredPermissions = setOf(
                    PermissionRequirement(Capability.LAUNCH_APP, "launch an allow-listed application"),
                ),
                description = "Launch an application from the explicit allow-list.",
            ),
        )
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.CREATE_NOTE,
                category = ActionCategory.NOTES,
                risk = ActionRisk.LOW,
                parameterKind = ParameterKind.CREATE_NOTE,
                requiredPermissions = setOf(
                    PermissionRequirement(Capability.WRITE_NOTES, "write a local note"),
                ),
                description = "Create a local note through a platform handler.",
            ),
        )
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.SET_REMINDER,
                category = ActionCategory.TASKS,
                risk = ActionRisk.MODERATE,
                parameterKind = ParameterKind.SET_REMINDER,
                requiredPermissions = setOf(
                    PermissionRequirement(Capability.WRITE_TASKS, "write a local reminder"),
                ),
                description = "Create a local reminder with bounded delay.",
            ),
        )
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.MEDIA_CONTROL,
                category = ActionCategory.MEDIA,
                risk = ActionRisk.LOW,
                parameterKind = ParameterKind.MEDIA_CONTROL,
                requiredPermissions = setOf(
                    PermissionRequirement(Capability.CONTROL_MEDIA, "control active media playback"),
                ),
                description = "Send a closed media command to a platform handler.",
            ),
        )
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.ACCESSIBILITY_CHANGE,
                category = ActionCategory.ACCESSIBILITY,
                risk = ActionRisk.HIGH,
                parameterKind = ParameterKind.ACCESSIBILITY,
                requiredPermissions = setOf(
                    PermissionRequirement(Capability.CHANGE_ACCESSIBILITY, "change an accessibility setting"),
                ),
                description = "Change an accessibility setting after explicit confirmation.",
            ),
        )
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.SPEAK,
                category = ActionCategory.SPEECH,
                risk = ActionRisk.LOW,
                parameterKind = ParameterKind.SPEAK,
                requiredPermissions = setOf(
                    PermissionRequirement(Capability.SPEAK, "produce spoken feedback"),
                ),
                description = "Speak a bounded local text response.",
            ),
        )
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.NAVIGATE_SETTINGS,
                category = ActionCategory.NAVIGATION,
                risk = ActionRisk.LOW,
                parameterKind = ParameterKind.SETTINGS_NAVIGATION,
                requiredPermissions = setOf(
                    PermissionRequirement(Capability.NAVIGATE_SETTINGS, "open a safe settings destination"),
                ),
                description = "Navigate to an allow-listed settings screen without changing a setting.",
            ),
        )
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.CANCEL,
                category = ActionCategory.SAFETY,
                risk = ActionRisk.LOW,
                parameterKind = ParameterKind.CANCEL,
                requiredPermissions = emptySet(),
                description = "Cancel a pending confirmation token.",
            ),
        )
        registry.register(
            ActionDefinition(
                typeId = DaymateActionTypes.SET_SYSTEM_SETTING,
                category = ActionCategory.SYSTEM,
                risk = ActionRisk.DANGEROUS,
                parameterKind = ParameterKind.SYSTEM_SETTING,
                requiredPermissions = setOf(
                    PermissionRequirement(Capability.CHANGE_SYSTEM_SETTING, "change a system setting"),
                ),
                description = "Reserved dangerous action; Phase 1 always rejects it before dispatch.",
            ),
        )
        return registry
    }
}

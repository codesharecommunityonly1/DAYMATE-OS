package com.daymate.apps.settings

/** Settings sections required by the DAYMATE product. */
enum class SettingsSection {
    NETWORK,
    BLUETOOTH,
    DISPLAY,
    SOUND,
    NOTIFICATIONS,
    APPLICATIONS,
    DEFAULT_APPS,
    STORAGE,
    BATTERY,
    PRIVACY,
    SECURITY,
    ACCESSIBILITY,
    LANGUAGE_INPUT,
    KEYBOARD_MOUSE,
    DATE_TIME,
    USERS_ACCOUNTS,
    SYSTEM_UPDATE,
    RECOVERY,
    ABOUT,
    VOICE_ASSISTANT,
}

/** A real navigation edge, not a UI placeholder. */
data class SettingsRoute(
    val from: SettingsSection,
    val to: SettingsSection,
)

class SettingsNavigator {
    private val history = ArrayDeque<SettingsSection>()
    private var current: SettingsSection = SettingsSection.ABOUT

    fun navigate(to: SettingsSection): SettingsRoute {
        val route = SettingsRoute(current, to)
        history.addLast(current)
        if (history.size > MAX_HISTORY) history.removeFirst()
        current = to
        return route
    }

    fun back(): SettingsSection? {
        val previous = history.removeLastOrNull() ?: return null
        current = previous
        return previous
    }

    fun current(): SettingsSection = current

    fun breadcrumb(): List<SettingsSection> = history.toList() + current

    companion object {
        const val MAX_HISTORY = 32
    }
}

/** Reports unsupported hardware truthfully instead of showing inert controls. */
object SettingsAvailability {
    fun isSupported(section: SettingsSection, hasBluetooth: Boolean, hasBattery: Boolean): Boolean =
        when (section) {
            SettingsSection.BLUETOOTH -> hasBluetooth
            SettingsSection.BATTERY -> hasBattery
            else -> true
        }
}

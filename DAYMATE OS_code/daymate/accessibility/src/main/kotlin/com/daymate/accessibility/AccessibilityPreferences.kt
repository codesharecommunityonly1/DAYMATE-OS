package com.daymate.accessibility

/** Accessibility preferences consumed by the typed core action model. */
data class AccessibilityPreferences(
    val largeText: Boolean = false,
    val highContrast: Boolean = false,
    val screenReader: Boolean = false,
    val reduceMotion: Boolean = false,
    val minimumTouchTargetDp: Int = DEFAULT_MIN_TOUCH_TARGET_DP,
) {
    init {
        require(minimumTouchTargetDp in MIN_TOUCH_TARGET_DP..MAX_TOUCH_TARGET_DP) {
            "touch target size is outside the supported range"
        }
    }

    companion object {
        const val MIN_TOUCH_TARGET_DP = 32
        const val DEFAULT_MIN_TOUCH_TARGET_DP = 48
        const val MAX_TOUCH_TARGET_DP = 128

        val DEFAULT = AccessibilityPreferences()
    }
}

class AccessibilityPreferenceStore(initial: AccessibilityPreferences = AccessibilityPreferences.DEFAULT) {
    private var current = initial

    fun current(): AccessibilityPreferences = current

    fun apply(change: AccessibilityChange): AccessibilityPreferences {
        current = when (change.setting) {
            AccessibilitySettingName.LARGE_TEXT -> current.copy(largeText = change.enabled)
            AccessibilitySettingName.HIGH_CONTRAST -> current.copy(highContrast = change.enabled)
            AccessibilitySettingName.SCREEN_READER -> current.copy(screenReader = change.enabled)
            AccessibilitySettingName.REDUCE_MOTION -> current.copy(reduceMotion = change.enabled)
        }
        return current
    }
}

enum class AccessibilitySettingName {
    LARGE_TEXT,
    HIGH_CONTRAST,
    SCREEN_READER,
    REDUCE_MOTION,
}

data class AccessibilityChange(
    val setting: AccessibilitySettingName,
    val enabled: Boolean,
)

package com.daymate.settings

/** Local settings model. Persistence is supplied by the future platform layer. */
data class SettingsPreferences(
    val languageTag: String,
    val pushToTalkOnly: Boolean,
    val localOnly: Boolean,
    val theme: Theme,
) {
    init {
        require(languageTag in SUPPORTED_LANGUAGES) { "language tag is not supported" }
    }

    companion object {
        val SUPPORTED_LANGUAGES = setOf("en", "en-IN", "hi", "hi-IN")
        val DEFAULT = SettingsPreferences(
            languageTag = "en",
            pushToTalkOnly = true,
            localOnly = true,
            theme = Theme.SYSTEM,
        )
    }
}

enum class Theme {
    SYSTEM,
    LIGHT,
    DARK,
    HIGH_CONTRAST,
}

class SettingsStore(initial: SettingsPreferences = SettingsPreferences.DEFAULT) {
    private var current = initial

    fun current(): SettingsPreferences = current

    fun update(transform: (SettingsPreferences) -> SettingsPreferences): SettingsPreferences {
        val candidate = transform(current)
        require(candidate.languageTag in SettingsPreferences.SUPPORTED_LANGUAGES) {
            "language tag is not supported"
        }
        current = candidate
        return current
    }
}

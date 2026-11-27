package com.daymate.apps.accessibility

/** Accessibility tools model. Speech output is supplied by a platform adapter. */
data class Announcement(
    val languageTag: String,
    val message: String,
    val interrupt: Boolean,
) {
    init {
        require(languageTag in setOf("en", "en-IN", "hi", "hi-IN")) { "language is not supported" }
        require(message.isNotBlank()) { "announcement must not be blank" }
        require(message.length <= 300) { "announcement is too long" }
    }
}

object AccessibilityToolkit {
    fun fontScale(largeText: Boolean): Float = if (largeText) 1.3f else 1.0f

    fun description(message: String, languageTag: String): Announcement =
        Announcement(languageTag, message, interrupt = false)

    fun errorDescription(languageTag: String): Announcement = when (languageTag) {
        "hi", "hi-IN" -> Announcement(languageTag, "कार्रवाई पूरी नहीं हुई। कृपया पुनः प्रयास करें।", true)
        else -> Announcement(languageTag, "Action did not complete. Please try again.", true)
    }
}

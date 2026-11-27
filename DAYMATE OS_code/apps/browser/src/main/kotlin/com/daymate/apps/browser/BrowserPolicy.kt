package com.daymate.apps.browser

/**
 * Offline-first browser URL policy.
 *
 * No network request is performed here. This model only records which URI
 * schemes a future platform layer may hand to a real browser component.
 */
enum class BrowserDecision {
    ALLOW_OFFLINE_PAGE,
    ALLOW_HTTP,
    REJECT,
}

object BrowserPolicy {
    private val ALLOWED_HTTP_HOSTS = setOf("daymate.local")

    fun decide(uri: String): BrowserDecision {
        if (uri.isBlank() || uri.length > 2_048) return BrowserDecision.REJECT
        return when {
            uri.startsWith("file:///sdcard/Daymate/", ignoreCase = true) -> BrowserDecision.ALLOW_OFFLINE_PAGE
            uri.startsWith("https://", ignoreCase = true) -> {
                val host = runCatching { java.net.URI(uri).host }.getOrNull()
                if (host in ALLOWED_HTTP_HOSTS) BrowserDecision.ALLOW_HTTP else BrowserDecision.REJECT
            }
            else -> BrowserDecision.REJECT
        }
    }
}

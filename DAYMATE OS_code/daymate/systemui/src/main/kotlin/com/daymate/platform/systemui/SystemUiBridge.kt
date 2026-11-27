package com.daymate.platform.systemui

/**
 * Integration boundary for a future SystemUI contribution.
 *
 * There are no `android.*` imports and no AOSP source context here. The real
 * integration requires an authorized Android 16 checkout and a Soong module.
 */
interface SystemUiBridge {
    val id: String
    fun publishStatus(status: DaymateSystemStatus)
    fun requestConfirmation(request: ConfirmationUiRequest)
}

data class DaymateSystemStatus(
    val listening: Boolean,
    val voiceSessionActive: Boolean,
    val offlineOnly: Boolean,
    val statusText: String,
) {
    init {
        require(statusText.length <= MAX_STATUS_LENGTH) { "status text exceeds the SystemUI budget" }
    }

    companion object {
        const val MAX_STATUS_LENGTH = 80
    }
}

/** Non-secret confirmation request. The token is a correlation identifier only. */
data class ConfirmationUiRequest(
    val token: String,
    val prompt: String,
    val expiresAtMillis: Long,
) {
    init {
        require(token.isNotBlank()) { "confirmation token must not be blank" }
        require(prompt.isNotBlank()) { "confirmation prompt must not be blank" }
        require(expiresAtMillis > 0L) { "confirmation expiry must be positive" }
    }
}

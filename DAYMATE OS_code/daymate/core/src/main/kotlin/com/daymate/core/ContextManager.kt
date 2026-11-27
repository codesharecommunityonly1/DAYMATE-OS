package com.daymate.core

enum class ConversationRole {
    USER,
    DAYMATE,
    SYSTEM,
}

data class ConversationTurn(
    val role: ConversationRole,
    val text: String,
    val timestampMillis: Long,
)

data class SessionContext(
    val sessionId: String,
    val languageTag: String,
    val startedAtMillis: Long,
)

/**
 * Minimal local, in-memory context for one session.
 *
 * No cloud store, database, disk write or background service is used. Text is
 * held only for the lifetime of the process and is never emitted by audit code.
 */
class ContextManager(
    private val maxTurns: Int = 16,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private var session: SessionContext? = null
    private var languageTag: String = "en"
    private val conversation = mutableListOf<ConversationTurn>()
    private var pendingAction: DaymateAction? = null
    private var pendingConfirmation: UserConfirmation? = null
    private var confirmationState: ConfirmationState = ConfirmationState.NONE

    init {
        require(maxTurns > 0) { "maxTurns must be positive" }
    }

    fun startSession(sessionId: String, initialLanguageTag: String): SessionContext {
        require(sessionId.isNotBlank()) { "session id must not be blank" }
        require(initialLanguageTag.isNotBlank()) { "language tag must not be blank" }
        session = SessionContext(
            sessionId = sessionId,
            languageTag = initialLanguageTag,
            startedAtMillis = clock(),
        )
        languageTag = initialLanguageTag
        conversation.clear()
        pendingAction = null
        pendingConfirmation = null
        confirmationState = ConfirmationState.NONE
        return requireNotNull(session)
    }

    fun currentSession(): SessionContext? = session

    fun setLanguage(tag: String) {
        require(tag.isNotBlank()) { "language tag must not be blank" }
        languageTag = tag
    }

    fun currentLanguage(): String = languageTag

    fun appendConversation(role: ConversationRole, text: String) {
        conversation += ConversationTurn(role, text, clock())
        while (conversation.size > maxTurns) {
            conversation.removeAt(0)
        }
    }

    fun conversationSnapshot(): List<ConversationTurn> = conversation.toList()

    fun setPending(action: DaymateAction, confirmation: UserConfirmation) {
        pendingAction = action
        pendingConfirmation = confirmation
        confirmationState = ConfirmationState.PENDING
        languageTag = action.languageTag
    }

    fun pendingAction(): DaymateAction? = pendingAction

    fun pendingConfirmation(): UserConfirmation? = pendingConfirmation

    fun confirmationState(): ConfirmationState = confirmationState

    fun markResolved(state: ConfirmationState) {
        confirmationState = state
        pendingAction = null
        pendingConfirmation = null
    }

    fun clearPending() {
        pendingAction = null
        pendingConfirmation = null
        confirmationState = ConfirmationState.NONE
    }

    /** Drops an expired pending confirmation and returns true when one existed. */
    fun expirePending(nowMillis: Long): Boolean {
        val confirmation = pendingConfirmation ?: return false
        if (nowMillis <= confirmation.expiresAtMillis) return false
        pendingAction = null
        pendingConfirmation = null
        confirmationState = ConfirmationState.EXPIRED
        return true
    }
}

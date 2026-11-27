package com.daymate.apps.assistant

/** Local assistant application model. It does not bind Android UI or services. */
data class AssistantMessage(
    val sequence: Long,
    val fromDaymate: Boolean,
    val text: String,
) {
    init {
        require(text.isNotBlank()) { "assistant message must not be blank" }
        require(text.length <= MAX_LENGTH) { "assistant message is too long" }
    }

    companion object {
        const val MAX_LENGTH = 1_000
    }
}

class AssistantConversation(private val maxMessages: Int = 100) {
    private val messages = ArrayDeque<AssistantMessage>()
    private var sequence = 0L

    fun add(fromDaymate: Boolean, text: String): AssistantMessage {
        val message = AssistantMessage(++sequence, fromDaymate, text)
        messages.addLast(message)
        while (messages.size > maxMessages) messages.removeFirst()
        return message
    }

    fun snapshot(): List<AssistantMessage> = messages.toList()
}

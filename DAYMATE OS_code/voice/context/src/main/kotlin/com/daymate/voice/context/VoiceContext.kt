package com.daymate.voice.context

enum class TurnRole {
    USER,
    DAYMATE,
    SYSTEM,
}

data class ConversationTurn(
    val sequence: Long,
    val role: TurnRole,
    val text: String,
)

/** Bounded in-memory context shared by NLU, planning and spoken responses. */
class VoiceContext(private val maxTurns: Int = DEFAULT_MAX_TURNS) {
    private val turns = ArrayDeque<ConversationTurn>()
    private var sequence = 0L

    init {
        require(maxTurns > 0) { "maxTurns must be positive" }
    }

    fun append(role: TurnRole, text: String): ConversationTurn? {
        if (text.isBlank()) return null
        sequence++
        val turn = ConversationTurn(sequence, role, text)
        turns.addLast(turn)
        while (turns.size > maxTurns) turns.removeFirst()
        return turn
    }

    fun snapshot(): List<ConversationTurn> = turns.toList()

    fun latestUserText(): String? = turns.asSequence()
        .filter { it.role == TurnRole.USER }
        .lastOrNull()?.text

    fun clear() {
        turns.clear()
    }

    companion object {
        const val DEFAULT_MAX_TURNS = 20
    }
}

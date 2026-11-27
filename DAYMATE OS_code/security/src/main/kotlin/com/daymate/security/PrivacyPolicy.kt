package com.daymate.security

/** Local privacy budget. Values are policy descriptors, not permissions. */
data class PrivacyBudget(
    val localOnly: Boolean,
    val retainAudio: Boolean,
    val retainTranscripts: Boolean,
    val transcriptRetentionMinutes: Int,
) {
    init {
        require(!retainAudio) { "audio retention is prohibited in Phase 1" }
        require(transcriptRetentionMinutes in 0..1440) { "retention must be 0..1440 minutes" }
        require(localOnly) { "remote processing is prohibited in Phase 1" }
    }

    companion object {
        val PHASE_1 = PrivacyBudget(
            localOnly = true,
            retainAudio = false,
            retainTranscripts = false,
            transcriptRetentionMinutes = 0,
        )
    }
}

/** Non-secret audit event used to record typed action decisions. */
data class AuditEvent(
    val sequence: Long,
    val actionTypeId: String,
    val permitted: Boolean,
) {
    init {
        require(sequence > 0L) { "audit sequence must be positive" }
        require(actionTypeId.isNotBlank()) { "action type must not be blank" }
    }
}

class AuditLog(private val maxEvents: Int = 200) {
    private val events = ArrayDeque<AuditEvent>()
    private var sequence = 0L

    fun record(actionTypeId: String, permitted: Boolean): AuditEvent {
        val event = AuditEvent(++sequence, actionTypeId, permitted)
        events.addLast(event)
        while (events.size > maxEvents) events.removeFirst()
        return event
    }

    fun snapshot(): List<AuditEvent> = events.toList()
}

/** Removes obvious secret prefixes before an event is written to a log. */
object SecretRedactor {
    fun redact(message: String): String = message
        .replace(Regex("(?i)(token|password|secret|key)\\s*[:=]\\s*\\S+"), "$1=[REDACTED]")
}

package com.daymate.notifications

/** Platform-neutral notification model. Notification reading requires a real runtime permission. */
data class NotificationChannel(
    val id: String,
    val label: String,
    val importance: Int,
) {
    init {
        require(id.matches(ID_PATTERN)) { "channel id is malformed" }
        require(label.isNotBlank()) { "channel label must not be blank" }
        require(importance in 1..5) { "importance must be 1..5" }
    }

    companion object {
        private val ID_PATTERN = Regex("^[a-z][a-z0-9_]{2,31}$")
    }
}

data class NotificationRecord(
    val id: String,
    val channelId: String,
    val title: String,
    val text: String,
    val postedAtMillis: Long,
) {
    init {
        require(id.isNotBlank()) { "notification id must not be blank" }
        require(title.length <= 120) { "notification title is too long" }
        require(text.length <= 1_000) { "notification text is too long" }
    }
}

class NotificationCenter(private val maxRecords: Int = 100) {
    private val channels = LinkedHashMap<String, NotificationChannel>()
    private val records = ArrayDeque<NotificationRecord>()

    fun registerChannel(channel: NotificationChannel): Boolean {
        if (channels.containsKey(channel.id)) return false
        channels[channel.id] = channel
        return true
    }

    fun post(record: NotificationRecord): Boolean {
        if (!channels.containsKey(record.channelId)) return false
        records.addLast(record)
        while (records.size > maxRecords) records.removeFirst()
        return true
    }

    fun visibleFor(channelId: String): List<NotificationRecord> =
        records.filter { it.channelId == channelId && (channels[channelId]?.importance ?: 0) >= 2 }

    fun clear() = records.clear()
}

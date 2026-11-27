package com.daymate.apps.calendar

data class CalendarEvent(
    val id: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
) {
    init {
        require(id.isNotBlank()) { "event id must not be blank" }
        require(title.isNotBlank()) { "event title must not be blank" }
        require(startMillis > 0L && endMillis > startMillis) { "event time range is invalid" }
    }
}

class CalendarStore {
    private val events = LinkedHashMap<String, CalendarEvent>()

    fun add(event: CalendarEvent): Boolean {
        if (events.containsKey(event.id)) return false
        events[event.id] = event
        return true
    }

    fun overlapping(start: Long, end: Long): List<CalendarEvent> =
        events.values.filter { it.startMillis < end && it.endMillis > start }
            .sortedBy { it.startMillis }
}

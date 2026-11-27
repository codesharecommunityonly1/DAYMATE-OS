package com.daymate.apps.clock

enum class ClockFormat {
    HOUR_12,
    HOUR_24,
}

data class TimerRequest(
    val durationSeconds: Int,
    val label: String,
) {
    init {
        require(durationSeconds in 1..86_400) { "timer duration must be 1..86400 seconds" }
        require(label.length <= 80) { "timer label is too long" }
    }
}

object ClockModel {
    private val TIME_ZONE = Regex("^[A-Za-z_]+/[A-Za-z_+\\-]+(/[A-Za-z_+\\-]+)?$")

    fun isValidTimeZone(id: String): Boolean = TIME_ZONE.matches(id)

    fun formatHour(hour: Int, format: ClockFormat): String = when (format) {
        ClockFormat.HOUR_24 -> hour.toString().padStart(2, '0')
        ClockFormat.HOUR_12 -> {
            val adjusted = hour % 12
            "${if (adjusted == 0) 12 else adjusted}${if (hour < 12) "AM" else "PM"}"
        }
    }

    fun timerEndsAt(nowMillis: Long, timer: TimerRequest): Long =
        nowMillis + timer.durationSeconds * 1_000L
}

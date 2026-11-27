package com.daymate.apps.media

enum class PlaybackState {
    IDLE,
    PLAYING,
    PAUSED,
}

data class MediaTrack(
    val id: String,
    val title: String,
    val durationMillis: Long,
) {
    init {
        require(id.isNotBlank()) { "track id must not be blank" }
        require(durationMillis > 0L) { "duration must be positive" }
    }
}

class MediaController(private val tracks: List<MediaTrack>) {
    private var index = 0
    private var state = PlaybackState.IDLE

    fun state(): PlaybackState = state

    fun current(): MediaTrack? = tracks.getOrNull(index)

    fun play(): Boolean {
        if (tracks.isEmpty()) return false
        state = PlaybackState.PLAYING
        return true
    }

    fun pause(): Boolean {
        if (state != PlaybackState.PLAYING) return false
        state = PlaybackState.PAUSED
        return true
    }

    fun next(): MediaTrack? {
        if (tracks.isEmpty()) return null
        index = (index + 1) % tracks.size
        return current()
    }

    fun stop() {
        state = PlaybackState.IDLE
    }
}

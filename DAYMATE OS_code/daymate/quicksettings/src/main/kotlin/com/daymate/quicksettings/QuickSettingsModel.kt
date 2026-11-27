package com.daymate.quicksettings

enum class QuickTileId {
    WIFI,
    BLUETOOTH,
    FLASHLIGHT,
    VOLUME,
    BRIGHTNESS,
    AIRPLANE,
}

data class QuickTile(
    val id: QuickTileId,
    val available: Boolean,
    val enabled: Boolean,
    val value: Int = 0,
) {
    init {
        require(value in 0..100) { "tile value must be 0..100" }
    }
}

class QuickSettingsController(initial: List<QuickTile>) {
    private val tiles = LinkedHashMap<QuickTileId, QuickTile>()
    private val unavailable = mutableSetOf<QuickTileId>()

    init {
        initial.forEach { tiles[it.id] = it }
    }

    fun toggle(id: QuickTileId): QuickTile? {
        val tile = tiles[id] ?: return null
        if (!tile.available || id in unavailable) return tile
        val updated = tile.copy(enabled = !tile.enabled)
        tiles[id] = updated
        return updated
    }

    fun setValue(id: QuickTileId, value: Int): QuickTile? {
        val tile = tiles[id] ?: return null
        if (!tile.available || id !in setOf(QuickTileId.VOLUME, QuickTileId.BRIGHTNESS)) return null
        val updated = tile.copy(value = value.coerceIn(0, 100), enabled = true)
        tiles[id] = updated
        return updated
    }

    fun markHardwareUnavailable(id: QuickTileId) {
        unavailable.add(id)
        tiles[id]?.let { tiles[id] = it.copy(available = false, enabled = false) }
    }

    fun snapshot(): List<QuickTile> = tiles.values.toList()
}

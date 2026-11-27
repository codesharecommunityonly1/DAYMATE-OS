package com.daymate.boot.bootconfiguration

data class BootEntry(
    val id: String,
    val label: String,
    val kernelPath: String,
    val ramdiskPath: String,
    val timeoutSeconds: Int,
) {
    init {
        require(id.matches(ID_PATTERN)) { "boot entry id is malformed" }
        require(label.isNotBlank()) { "boot label must not be blank" }
        require(kernelPath.startsWith("/") && ramdiskPath.startsWith("/")) { "paths must be absolute" }
        require(timeoutSeconds in 0..120) { "timeout must be 0..120 seconds" }
    }

    companion object {
        private val ID_PATTERN = Regex("^[a-z][a-z0-9_-]{2,31}$")
    }
}

class BootConfiguration(private val entries: List<BootEntry>) {
    init {
        require(entries.isNotEmpty()) { "at least one boot entry is required" }
        require(entries.map { it.id }.toSet().size == entries.size) { "duplicate boot entry" }
    }

    fun default(): BootEntry = entries.first()

    fun find(id: String): BootEntry? = entries.firstOrNull { it.id == id }

    fun all(): List<BootEntry> = entries
}

package com.daymate.launcher

/** Platform-neutral launcher entry; a platform layer maps this to a real launch intent. */
data class LauncherEntry(
    val packageName: String,
    val label: String,
) {
    init {
        require(packageName.matches(PACKAGE_PATTERN)) { "package name is malformed" }
        require(label.isNotBlank()) { "launcher label must not be blank" }
    }

    companion object {
        private val PACKAGE_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
    }
}

/** Bounded, duplicate-free launcher model. It does not launch processes. */
class LauncherModel(private val maxPinned: Int = DEFAULT_MAX_PINNED) {
    private val pinned = LinkedHashMap<String, LauncherEntry>()

    fun pin(entry: LauncherEntry): Boolean {
        if (pinned.containsKey(entry.packageName) || pinned.size >= maxPinned) return false
        pinned[entry.packageName] = entry
        return true
    }

    fun unpin(packageName: String): Boolean = pinned.remove(packageName) != null

    fun pinnedEntries(): List<LauncherEntry> = pinned.values.toList()

    companion object {
        const val DEFAULT_MAX_PINNED = 8
    }
}

package com.daymate.apps.launcher

data class DrawerApp(
    val packageName: String,
    val label: String,
    val keywords: Set<String> = emptySet(),
)

class AppDrawer(apps: Collection<DrawerApp>) {
    private val all = apps.toList()

    fun search(query: String): List<DrawerApp> {
        val needle = query.trim()
        if (needle.isEmpty()) return all
        return all.filter { app ->
            app.label.contains(needle, ignoreCase = true) ||
                app.packageName.contains(needle, ignoreCase = true) ||
                app.keywords.any { it.contains(needle, ignoreCase = true) }
        }
    }
}

class RecentApps(private val limit: Int = 8) {
    private val recent = ArrayDeque<String>()

    fun launched(packageName: String) {
        recent.remove(packageName)
        recent.addFirst(packageName)
        while (recent.size > limit) recent.removeLast()
    }

    fun snapshot(): List<String> = recent.toList()
}

object KeyboardNavigation {
    fun nextIndex(current: Int, size: Int, forward: Boolean): Int {
        if (size <= 0) return -1
        return if (forward) (current + 1) % size else ((current - 1) + size) % size
    }
}

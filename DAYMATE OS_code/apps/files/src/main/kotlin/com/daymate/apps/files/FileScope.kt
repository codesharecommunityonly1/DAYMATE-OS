package com.daymate.apps.files

/**
 * Declarative file scope for the future Files application.
 *
 * This performs no filesystem access. A platform layer must enforce real
 * permissions and sandbox paths before any I/O.
 */
data class FileScope(val rootPath: String) {
    init {
        require(rootPath.startsWith("/") && rootPath.length > 1) { "root path must be absolute" }
        require(!rootPath.contains("..")) { "root path must not contain traversal segments" }
    }
}

enum class FileSort {
    NAME,
    MODIFIED,
    SIZE,
}

data class FileQuery(
    val scope: FileScope,
    val nameContains: String?,
    val sort: FileSort,
) {
    fun matches(name: String): Boolean =
        nameContains.isNullOrBlank() || name.contains(nameContains, ignoreCase = true)
}

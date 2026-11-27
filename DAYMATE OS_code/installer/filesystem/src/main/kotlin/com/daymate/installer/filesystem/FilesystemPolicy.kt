package com.daymate.installer.filesystem

/** Filesystem types approved for a typed format plan. */
enum class FilesystemType {
    EXT4,
    EROFS,
    VFAT,
}

/** Operations representable by a format plan. Only FORMAT is approved. */
enum class FormatOperation {
    FORMAT,
    VERIFY,
}

/**
 * Typed formatting request. It contains no command text and cannot express a
 * shell invocation. This model never formats a device.
 */
data class FormatPlan(
    val filesystem: FilesystemType,
    val operation: FormatOperation,
    val target: String,
)

/** Describes an approved mount. This model never mounts a filesystem. */
data class MountPlan(
    val sourcePath: String,
    val mountPoint: String,
    val filesystem: String,
    val readOnly: Boolean,
) {
    init {
        require(sourcePath.startsWith("/") && mountPoint.startsWith("/")) { "paths must be absolute" }
        require(filesystem in setOf("ext4", "erofs", "vfat")) { "unsupported filesystem" }
        require(mountPoint != "/system" || readOnly) { "system must be mounted read-only" }
    }
}

object FilesystemPolicy {
    private val FORMAT_TARGET = Regex("^/dev/[A-Za-z0-9][A-Za-z0-9._-]*$")

    fun isSafe(plan: MountPlan): Boolean =
        !plan.mountPoint.contains("..") && !plan.sourcePath.contains("..")

    /** Default-deny check for a typed format plan. No command string is accepted. */
    fun isFormatAllowed(plan: FormatPlan): Boolean =
        plan.operation == FormatOperation.FORMAT &&
            FORMAT_TARGET.matches(plan.target) &&
            !plan.target.contains("..")
}

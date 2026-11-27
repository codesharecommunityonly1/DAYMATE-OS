package com.daymate.shell

/** Platform-neutral shell surfaces. No Android Activity or View class is referenced here. */
enum class ShellSurface {
    ASSISTANT,
    NOTES,
    TASKS,
    FILES,
    BROWSER,
    SETTINGS,
}

/**
 * Describes the order in which DAYMATE presents adaptive surfaces.
 *
 * A future Android or AOSP layer maps these values to real navigation
 * components. This model only validates the intent and keeps it testable.
 */
data class AdaptiveShellLayout(
    val surfaces: List<ShellSurface>,
    val primary: ShellSurface,
) {
    init {
        require(surfaces.isNotEmpty()) { "shell layout must contain at least one surface" }
        require(surfaces.size <= MAX_SURFACES) { "shell layout has too many surfaces" }
        require(surfaces.toSet().size == surfaces.size) { "shell surface duplicated" }
        require(primary in surfaces) { "primary surface must be present in the layout" }
    }

    companion object {
        const val MAX_SURFACES = 6

        val DEFAULT = AdaptiveShellLayout(
            surfaces = ShellSurface.entries.toList(),
            primary = ShellSurface.ASSISTANT,
        )
    }
}

/** Result of choosing a surface without performing navigation. */
data class SurfaceSelection(
    val surface: ShellSurface,
    val reason: String,
)

object AdaptiveShell {
    fun select(layout: AdaptiveShellLayout, requested: ShellSurface?): SurfaceSelection =
        if (requested != null && requested in layout.surfaces) {
            SurfaceSelection(requested, "explicitly requested")
        } else {
            SurfaceSelection(layout.primary, "fallback to primary surface")
        }
}

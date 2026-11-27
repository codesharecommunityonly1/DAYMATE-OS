package com.daymate.graphics

/** Window classes used by the future adaptive shell implementation. */
enum class WindowSizeClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

data class WindowMetrics(
    val widthDp: Int,
    val heightDp: Int,
    val density: Float,
) {
    init {
        require(widthDp > 0 && heightDp > 0) { "window dimensions must be positive" }
        require(density in 0.75f..4.0f) { "density is outside the supported range" }
    }
}

object AdaptiveLayoutPolicy {
    fun sizeClass(metrics: WindowMetrics): WindowSizeClass = when {
        metrics.widthDp < 600 -> WindowSizeClass.COMPACT
        metrics.widthDp < 1_200 -> WindowSizeClass.MEDIUM
        else -> WindowSizeClass.EXPANDED
    }

    fun columns(metrics: WindowMetrics): Int = when (sizeClass(metrics)) {
        WindowSizeClass.COMPACT -> 1
        WindowSizeClass.MEDIUM -> 2
        WindowSizeClass.EXPANDED -> 3
    }
}

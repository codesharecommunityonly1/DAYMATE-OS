package com.daymate.graphics.adaptiveui

import com.daymate.graphics.WindowSizeClass

enum class PaneCount {
    ONE,
    TWO,
    THREE,
}

object AdaptiveUiPolicy {
    fun panes(sizeClass: WindowSizeClass): PaneCount = when (sizeClass) {
        WindowSizeClass.COMPACT -> PaneCount.ONE
        WindowSizeClass.MEDIUM -> PaneCount.TWO
        WindowSizeClass.EXPANDED -> PaneCount.THREE
    }

    fun supportsKeyboardShortcuts(sizeClass: WindowSizeClass): Boolean =
        sizeClass != WindowSizeClass.COMPACT
}

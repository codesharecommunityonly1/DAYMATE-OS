package com.daymate.design

import kotlin.math.pow

/** Shared design constraints. Values are platform-neutral and unit-testable. */
object DesignTokens {
    const val MIN_TOUCH_TARGET_DP = 48
    const val BODY_TEXT_SP = 16
    const val MIN_CONTRAST_RATIO = 4.5
    const val SURFACE = "#FFFFFFFF"
    const val ON_SURFACE = "#FF111111"
    const val PRIMARY = "#FF1B6EF3"
}

/** WCAG-style relative luminance/contrast calculation for two ARGB hex colors. */
object ContrastCalculator {
    fun contrastRatio(firstArgb: String, secondArgb: String): Double {
        val first = luminance(firstArgb)
        val second = luminance(secondArgb)
        val lighter = maxOf(first, second)
        val darker = minOf(first, second)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun luminance(argb: String): Double {
        require(argb.length == 9 && argb.startsWith("#")) { "color must be #AARRGGBB" }
        val red = channel(argb.substring(3, 5))
        val green = channel(argb.substring(5, 7))
        val blue = channel(argb.substring(7, 9))
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }

    private fun channel(hex: String): Double {
        val value = hex.toInt(16) / 255.0
        return if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
    }
}

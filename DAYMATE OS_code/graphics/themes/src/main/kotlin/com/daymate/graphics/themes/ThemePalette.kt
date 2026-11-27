package com.daymate.graphics.themes

import com.daymate.design.ContrastCalculator

data class ThemePalette(
    val name: String,
    val background: String,
    val foreground: String,
) {
    init {
        require(name.isNotBlank()) { "theme name must not be blank" }
        require(ContrastCalculator.contrastRatio(background, foreground) >= 4.5) {
            "theme contrast is below the accessibility minimum"
        }
    }

    companion object {
        val LIGHT = ThemePalette("light", "#FFFFFFFF", "#FF111111")
        val DARK = ThemePalette("dark", "#FF111111", "#FFFFFFFF")
        val HIGH_CONTRAST = ThemePalette("high_contrast", "#FF000000", "#FFFFFFFF")
    }
}

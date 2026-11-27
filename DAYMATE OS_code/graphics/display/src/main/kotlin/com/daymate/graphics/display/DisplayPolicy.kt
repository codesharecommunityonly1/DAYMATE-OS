package com.daymate.graphics.display

data class DisplayMode(
    val width: Int,
    val height: Int,
    val refreshHz: Int,
    val densityDpi: Int,
) {
    init {
        require(width >= 640 && height >= 480) { "display resolution is too small" }
        require(refreshHz in 30..240) { "refresh rate is outside the supported range" }
        require(densityDpi in 96..640) { "density is outside the supported range" }
    }
}

object DisplayPolicy {
    fun scaleFor(mode: DisplayMode, baseDensity: Int = 160): Float =
        (mode.densityDpi.toFloat() / baseDensity.toFloat()).coerceIn(0.75f, 3.0f)
}

package com.daymate.graphics.rendering

/** Frame budget guardrail. No rendering implementation is performed here. */
object FrameBudget {
    const val TARGET_FRAME_MS = 16.7

    fun canMeetBudget(estimatedWorkMs: Double): Boolean = estimatedWorkMs <= TARGET_FRAME_MS

    fun maxLayers(frameTimeMs: Double, costPerLayerMs: Double): Int {
        require(frameTimeMs > 0.0 && costPerLayerMs > 0.0) { "timings must be positive" }
        return (frameTimeMs / costPerLayerMs).toInt()
    }
}

# Graphics and adaptive layout

`src/main/kotlin/com/daymate/graphics/AdaptiveLayoutPolicy.kt` computes window
size classes and column counts from bounded window metrics. It is independent
of Android `WindowMetrics`, Compose or SurfaceFlinger.

A future UI layer maps these decisions to real layouts. Accessibility
preferences and design tokens from `daymate/accessibility` and `daymate/design`
must be applied at that boundary. No rendering engine is implemented here.

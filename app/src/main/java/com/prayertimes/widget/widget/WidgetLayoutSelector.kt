package com.prayertimes.widget.widget

/**
 * Responsive widget layout variants covering phones, foldable cover displays
 * (e.g. Samsung Galaxy Z Fold 3 outer display), and unfolded inner / tablet displays.
 */
enum class WidgetLayoutVariant {
    /** 2×2 compact hero-only layout (< 210dp wide). */
    COMPACT,

    /** Narrow cover-screen 3×2 grid layout (210–299dp wide, < 210dp tall). */
    COVER_GRID,

    /** Standard phone 4×2 6-column horizontal strip (300–419dp wide, < 210dp tall). */
    MEDIUM_STRIP,

    /** Unfolded foldable / tablet wide split-pane layout (>= 420dp wide, < 210dp tall). */
    WIDE_UNFOLDED,

    /** Expanded tall vertical list layout (>= 210dp wide and >= 210dp tall). */
    LARGE_VERTICAL
}

/**
 * Pure-Kotlin layout selector used for API 26–30 fallback sizing and unit-tested breakpoints.
 */
object WidgetLayoutSelector {

    fun select(minWidthDp: Int, minHeightDp: Int): WidgetLayoutVariant = when {
        minWidthDp < 210 -> WidgetLayoutVariant.COMPACT
        minHeightDp >= 210 -> WidgetLayoutVariant.LARGE_VERTICAL
        minWidthDp >= 420 -> WidgetLayoutVariant.WIDE_UNFOLDED
        minWidthDp < 300 -> WidgetLayoutVariant.COVER_GRID
        else -> WidgetLayoutVariant.MEDIUM_STRIP
    }
}

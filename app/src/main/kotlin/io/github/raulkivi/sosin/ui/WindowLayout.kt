package io.github.raulkivi.sosin.ui

/**
 * How the app arranges itself in a window of a given size.
 *
 * @property sideNavigation the tabs stand at the side instead of the bottom: on a low and wide window
 *   (a phone on its side) a bottom bar would take a quarter of the height.
 * @property twoPanes the Send tab shows the history beside it: on an unfolded phone or a tablet.
 */
data class WindowLayout(val sideNavigation: Boolean, val twoPanes: Boolean) {
    companion object {
        /** Below this height a bottom tab bar leaves too little room for the content. */
        const val MIN_HEIGHT_FOR_BOTTOM_TABS_DP = 480

        /** From this width on two panes fit side by side (Material's "expanded" width). */
        const val MIN_WIDTH_FOR_TWO_PANES_DP = 840

        fun of(widthDp: Int, heightDp: Int) = WindowLayout(
            sideNavigation = heightDp < MIN_HEIGHT_FOR_BOTTOM_TABS_DP && widthDp > heightDp,
            twoPanes = widthDp >= MIN_WIDTH_FOR_TWO_PANES_DP,
        )
    }
}

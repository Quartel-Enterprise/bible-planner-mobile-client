package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

/*
 * Why: the selection panel sits beside the reader on wide screens and over its bottom on narrow ones, which the
 * shared root's width decides (LocalIsWideLayout) and the SwiftUI panel can't measure from inside its pane. It
 * inherits NativeScreen's members too, so it can't be a fun interface; the ktlint rule only counts its own.
 */
@Suppress("ktlint:quare:fun-interface-required")
interface NativeVerseSelectionScreen : NativeScreen {
    fun onWideLayoutChange(isWide: Boolean)
}

/*
 * Why: on narrow screens the panel only covers the reader's bottom, so the reader above it keeps taking taps that
 * grow the selection; Compose sizes the panel's view to the height the SwiftUI panel reports here. Compose state, so
 * the entry follows each change without Swift holding a Compose type.
 */
class NativeVerseSelectionHost internal constructor() {
    // Why: points, which are Compose's dp on iOS, home indicator included.
    internal var panelHeightPoints by mutableFloatStateOf(0f)
        private set

    fun onPanelHeightChange(heightPoints: Double) {
        panelHeightPoints = heightPoints.toFloat()
    }
}

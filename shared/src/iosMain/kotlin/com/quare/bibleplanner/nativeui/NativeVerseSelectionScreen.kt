package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

// Why: the selection panel sits beside the reader on wide screens and over its bottom on narrow ones.
interface NativeVerseSelectionScreen :
    NativeScreen,
    NativeWideLayoutAware

/*
 * Why: on narrow screens the panel only covers the reader's bottom, so the reader above it keeps taking taps that
 * grow the selection; Compose sizes the panel's view to the height the SwiftUI panel reports here. Compose state, so
 * the entry follows each change without Swift holding a Compose type.
 */
class NativeVerseSelectionHost internal constructor(
    // Why: the SwiftUI root sizes the panel itself, so it follows the height without reading Compose state.
    private val onPanelHeightReported: (Double) -> Unit = {},
) {
    // Why: points, which are Compose's dp on iOS, home indicator included.
    internal var panelHeightPoints by mutableFloatStateOf(0f)
        private set

    fun onPanelHeightChange(heightPoints: Double) {
        panelHeightPoints = heightPoints.toFloat()
        onPanelHeightReported(heightPoints)
    }
}

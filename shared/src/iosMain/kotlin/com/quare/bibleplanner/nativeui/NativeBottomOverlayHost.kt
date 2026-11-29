package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

/*
 * Why: the root snackbars are drawn by Compose, which can't measure a bar at the bottom of a SwiftUI screen, so the
 * screen reports its height here and the entry reserves it, as the Compose screen did with
 * ReserveBottomOverlayHeightEffect. Compose state, so the reservation follows each change.
 */
class NativeBottomOverlayHost internal constructor() {
    // Why: points, which are Compose's dp on iOS; the bar's top measured from the window's bottom edge.
    internal var heightPoints by mutableFloatStateOf(0f)
        private set

    fun onHeightChange(heightPoints: Double) {
        this.heightPoints = heightPoints.toFloat()
    }
}

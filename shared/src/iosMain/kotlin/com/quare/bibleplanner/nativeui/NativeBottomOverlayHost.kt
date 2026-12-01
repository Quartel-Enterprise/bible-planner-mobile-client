package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

/*
 * Why: the root snackbars stay above a bar at the bottom of a SwiftUI screen, which only the screen can measure, so
 * the screen reports its height here. The Compose entry reserves it, as the Compose screen did with
 * ReserveBottomOverlayHeightEffect, reading the Compose state so the reservation follows each change; the SwiftUI
 * root hears each change through onHeightReported.
 */
class NativeBottomOverlayHost internal constructor(
    private val onHeightReported: (Double) -> Unit = {},
) {
    // Why: points, which are Compose's dp on iOS; the bar's top measured from the window's bottom edge.
    internal var heightPoints by mutableFloatStateOf(0f)
        private set

    fun onHeightChange(heightPoints: Double) {
        this.heightPoints = heightPoints.toFloat()
        onHeightReported(heightPoints)
    }
}

package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

/*
 * Why: the root snackbars stay above the SwiftUI reader's bottom bar, which only the screen can measure, so it reports
 * the bar's height here. The Compose entry reserves it from the Compose state; the SwiftUI root hears each change
 * through onBottomBarHeightReported.
 */
class NativeReadHost internal constructor(
    private val onBottomBarHeightReported: (Double) -> Unit = {},
) {
    // Why: points, which are Compose's dp on iOS; zero while vertical reading hides the bar.
    internal var bottomBarHeightPoints by mutableFloatStateOf(0f)
        private set

    fun onBottomBarHeightChange(heightPoints: Double) {
        bottomBarHeightPoints = heightPoints.toFloat()
        onBottomBarHeightReported(heightPoints)
    }
}

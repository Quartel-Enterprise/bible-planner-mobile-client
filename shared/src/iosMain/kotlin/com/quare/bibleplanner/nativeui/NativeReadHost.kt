package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

/*
 * Why: the Compose entry draws what stays shared around the SwiftUI reader (the day completion banner, and the
 * snackbars kept above the reader's bottom bar), so the SwiftUI screen reports here what only it knows. Compose state,
 * so the entry follows each change without Swift holding a Compose type.
 */
class NativeReadHost internal constructor() {
    // Why: points, which are Compose's dp on iOS; zero while vertical reading hides the bar.
    internal var bottomBarHeightPoints by mutableFloatStateOf(0f)
        private set

    internal var dayCompletionBanner by mutableStateOf<PlanDayLocationModel?>(null)
        private set

    fun onBottomBarHeightChange(heightPoints: Double) {
        bottomBarHeightPoints = heightPoints.toFloat()
    }

    fun onDayCompletionBannerChange(day: PlanDayLocationModel?) {
        dayCompletionBanner = day
    }
}

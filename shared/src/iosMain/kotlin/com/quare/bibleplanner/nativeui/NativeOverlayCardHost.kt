package com.quare.bibleplanner.nativeui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * Why: a SwiftUI card floating over the shared root must take only its own room, or its view would swallow the taps
 * meant for the screen below, and Compose can't measure a hosted view's content. So the card tells Compose here
 * whether it shows and how tall it is, and Compose hosts its view at that height only while either says so (the
 * height outlives the visibility for the card's exit animation). Compose state, so the overlay follows each change.
 */
class NativeOverlayCardHost internal constructor() {
    internal var isVisible by mutableStateOf(false)
        private set

    // Why: points, which are Compose's dp on iOS.
    internal var heightPoints by mutableFloatStateOf(0f)
        private set

    internal val isHosted: Boolean
        get() = isVisible || heightPoints > 0f

    fun onVisibilityChange(isVisible: Boolean) {
        this.isVisible = isVisible
    }

    fun onHeightChange(heightPoints: Double) {
        this.heightPoints = heightPoints.toFloat()
    }
}

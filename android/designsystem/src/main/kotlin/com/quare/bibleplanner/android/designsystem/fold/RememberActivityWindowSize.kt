package com.quare.bibleplanner.android.designsystem.fold

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.window.layout.WindowMetricsCalculator

/*
 * Why: the fold's bounds are in the activity window's pixels, and inside a dialog the window Compose reports is the
 * dialog's own. Previews and tests have no activity and fall back to the window they are composed in.
 */
@Composable
internal fun rememberActivityWindowSize(): IntSize {
    val activity = LocalActivity.current
    val configuration = LocalConfiguration.current
    val composedWindowSize = LocalWindowInfo.current.containerSize
    return remember(activity, configuration, composedWindowSize) {
        activity
            ?.let(WindowMetricsCalculator.getOrCreate()::computeCurrentWindowMetrics)
            ?.bounds
            ?.let { bounds ->
                IntSize(
                    width = bounds.width(),
                    height = bounds.height(),
                )
            } ?: composedWindowSize
    }
}

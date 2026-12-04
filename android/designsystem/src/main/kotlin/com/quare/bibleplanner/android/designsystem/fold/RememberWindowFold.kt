package com.quare.bibleplanner.android.designsystem.fold

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/*
 * Why: a foldable's hinge splits the window in two halves, and a pane that straddles it is cut by the crease or by a
 * physical gap. The bounds are in the window's pixels. Null on a device with no fold in the window, and in previews
 * and tests, which have no activity.
 */
@Composable
fun rememberWindowFold(): WindowFold? {
    val activity = LocalActivity.current
    val fold by produceState<WindowFold?>(
        initialValue = null,
        key1 = activity,
    ) {
        if (activity == null) return@produceState
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { layoutInfo ->
            value = layoutInfo.displayFeatures
                .filterIsInstance<FoldingFeature>()
                .firstOrNull()
                ?.toWindowFold()
        }
    }
    return fold
}

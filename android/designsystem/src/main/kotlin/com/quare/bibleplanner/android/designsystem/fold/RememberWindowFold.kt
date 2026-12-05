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
fun rememberWindowFold(): WindowFold? = rememberWindowFoldReading().fold

/*
 * Why: the window's layout is read asynchronously, so the first frames of an activity have no fold yet. A caller
 * that would act on "no fold" (opening a panel beside a screen, say) waits for isKnown instead.
 */
@Composable
fun rememberWindowFoldReading(): WindowFoldReading {
    val activity = LocalActivity.current
    val reading by produceState(
        initialValue = WindowFoldReading(
            fold = null,
            isKnown = activity == null,
        ),
        key1 = activity,
    ) {
        if (activity == null) return@produceState
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { layoutInfo ->
            value = WindowFoldReading(
                fold = layoutInfo.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull()
                    ?.toWindowFold(),
                isKnown = true,
            )
        }
    }
    return reading
}

package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val foldPaneMinWidth = 280.dp
private val flatFoldMinWidth = 840.dp

/*
 * Why: one place for how a full-window screen splits its two panes at a vertical hinge. The fold is in
 * left-to-right window pixels, so the start pane is mirrored in right-to-left. A hinge leaving too little room on
 * either side keeps the screen's default split, and so does a fold lying flat in a window under 840dp, which
 * divides nothing there.
 */
@Composable
fun rememberFoldPaneSplit(windowWidthPx: Int): WindowFoldPaneSplit? {
    val fold = LocalWindowFold.current?.takeIf { it.orientation == WindowFoldOrientation.VERTICAL } ?: return null
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    return remember(fold, windowWidthPx, density, layoutDirection) {
        with(density) {
            val startPx = if (layoutDirection == LayoutDirection.Ltr) {
                fold.bounds.left
            } else {
                windowWidthPx - fold.bounds.right
            }
            val endPx = windowWidthPx - startPx - fold.bounds.width
            val minPanePx = foldPaneMinWidth.roundToPx()
            val shapesWindow = fold.isHalfOpened || windowWidthPx >= flatFoldMinWidth.roundToPx()
            if (shapesWindow && startPx >= minPanePx && endPx >= minPanePx) {
                WindowFoldPaneSplit(
                    startPaneWidth = startPx.toDp(),
                    foldWidth = fold.bounds.width.toDp(),
                )
            } else {
                null
            }
        }
    }
}

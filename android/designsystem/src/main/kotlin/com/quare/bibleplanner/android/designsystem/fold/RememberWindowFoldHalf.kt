package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/*
 * Why: one place for which half of a folded window a sheet or a dialog takes, under the rules the screens follow:
 * a vertical hinge splits the window as rememberFoldPaneSplit says, and a window standing half open counts from
 * foldLayoutMinWidth, which leaves a flip phone as it is. The sizes come from the activity's window, since inside a
 * sheet or a dialog the window Compose reports is their own. Null with no fold, or one that splits nothing.
 */
@Composable
fun rememberWindowFoldHalf(): WindowFoldHalf? {
    val fold = LocalWindowFold.current ?: return null
    val windowSize = rememberActivityWindowSize()
    val bookSplit = rememberFoldPaneSplit(windowWidthPx = windowSize.width)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    return remember(fold, windowSize, bookSplit, density, layoutDirection) {
        with(density) {
            val windowWidth = windowSize.width.toDp()
            when {
                bookSplit != null -> {
                    val startInset = bookSplit.startPaneWidth + bookSplit.foldWidth
                    val halfCenterPx = if (layoutDirection == LayoutDirection.Ltr) {
                        (fold.bounds.right + windowSize.width) / 2
                    } else {
                        fold.bounds.left / 2
                    }
                    WindowFoldHalf(
                        startInset = startInset,
                        topInset = 0.dp,
                        width = windowWidth - startInset,
                        centerOffset = IntOffset(
                            x = halfCenterPx - windowSize.width / 2,
                            y = 0,
                        ),
                        isLyingFlat = false,
                    )
                }

                fold.isTabletop && windowWidth >= foldLayoutMinWidth -> WindowFoldHalf(
                    startInset = 0.dp,
                    topInset = fold.bounds.bottom.toDp(),
                    width = windowWidth,
                    centerOffset = IntOffset(
                        x = 0,
                        y = (fold.bounds.bottom + windowSize.height) / 2 - windowSize.height / 2,
                    ),
                    isLyingFlat = true,
                )

                else -> null
            }
        }
    }
}

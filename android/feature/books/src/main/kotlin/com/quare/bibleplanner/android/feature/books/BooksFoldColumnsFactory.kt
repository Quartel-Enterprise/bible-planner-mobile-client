package com.quare.bibleplanner.android.feature.books

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldOrientation

private val sidePadding = 16.dp
private val minScreenWidth = 600.dp
private val minColumnWidth = 200.dp

/*
 * Why: on a foldable opened like a book the books fill two halves that mirror each other around the hinge, so the
 * groups carry on across it and no row or card is drawn over it. Null when the fold doesn't cross this screen (a
 * book open in the panel beside the list takes the other half), or leaves too little room on one side.
 */
internal fun createBooksFoldColumns(
    fold: WindowFold?,
    screenBounds: IntRect?,
    density: Density,
): BooksFoldColumns? {
    if (fold == null || screenBounds == null || fold.orientation != WindowFoldOrientation.VERTICAL) return null
    return with(density) {
        val screenWidth = screenBounds.width.toDp()
        val hingeStart = (fold.bounds.left - screenBounds.left).toDp()
        val hingeEnd = (fold.bounds.right - screenBounds.left).toDp()
        val columnWidth = minOf(hingeStart, screenWidth - hingeEnd) - sidePadding
        if (screenWidth < minScreenWidth || columnWidth < minColumnWidth) {
            null
        } else {
            BooksFoldColumns(
                startPadding = hingeStart - columnWidth,
                endPadding = screenWidth - hingeEnd - columnWidth,
                columnWidth = columnWidth,
                gap = hingeEnd - hingeStart,
            )
        }
    }
}

package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.ui.unit.Dp

// Why: the first of two columns ends before a vertical hinge and the gap between them covers the hinge.
data class FoldColumnSplit(
    val startColumnWidth: Dp,
    val gap: Dp,
)

/*
 * Why: one place for how two columns inside a padded screen meet a vertical hinge. The first column loses what
 * lies before it (a navigation rail, an inset, the screen's padding) and half the columns' own spacing, so the
 * spacing sits evenly around the hinge. A first column narrower than its minimum keeps the screen's default
 * layout, since a wider one would run across the hinge.
 */
fun WindowFoldPaneSplit.toColumnSplit(
    startOffset: Dp,
    columnSpacing: Dp,
    startColumnMinWidth: Dp,
): FoldColumnSplit? {
    val startColumnWidth = startPaneWidth - startOffset - columnSpacing / 2
    return if (startColumnWidth >= startColumnMinWidth) {
        FoldColumnSplit(
            startColumnWidth = startColumnWidth,
            gap = foldWidth + columnSpacing,
        )
    } else {
        null
    }
}

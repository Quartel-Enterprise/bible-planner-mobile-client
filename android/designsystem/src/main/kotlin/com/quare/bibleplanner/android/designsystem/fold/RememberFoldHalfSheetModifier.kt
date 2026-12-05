package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity

/*
 * Why: over a folded window a bottom sheet takes one half, so nothing to read or tap lies across the hinge. The
 * padding covers the other half and the hinge. Open like a book the sheet is centered in the half after the hinge;
 * standing half open it is left the height of the half lying flat. Call it outside the sheet, where the window is
 * still the activity's.
 */
@Composable
fun rememberFoldHalfSheetModifier(): Modifier {
    val fold = LocalWindowFold.current ?: return Modifier
    val windowSize = rememberActivityWindowSize()
    val bookSplit = rememberFoldPaneSplit(windowWidthPx = windowSize.width)
    val density = LocalDensity.current
    return when {
        bookSplit != null -> Modifier.padding(start = bookSplit.startPaneWidth + bookSplit.foldWidth)
        fold.isTabletop -> Modifier.padding(top = with(density) { fold.bounds.bottom.toDp() })
        else -> Modifier
    }
}

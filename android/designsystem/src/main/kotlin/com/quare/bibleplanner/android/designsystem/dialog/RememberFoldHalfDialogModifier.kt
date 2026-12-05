package com.quare.bibleplanner.android.designsystem.dialog

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.fold.rememberActivityWindowSize
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit

private val halfMargin = 24.dp

/*
 * Why: FoldHalfDialogEffect moves a dialog to one half of a folded window, and a dialog wider or taller than that
 * half would still reach across the hinge. This keeps it inside the half, with a margin on each side.
 */
@Composable
fun rememberFoldHalfDialogModifier(): Modifier {
    val fold = LocalWindowFold.current ?: return Modifier
    val windowSize = rememberActivityWindowSize()
    val bookSplit = rememberFoldPaneSplit(windowWidthPx = windowSize.width)
    val density = LocalDensity.current
    return with(density) {
        when {
            bookSplit != null -> Modifier.widthIn(
                max = windowSize.width.toDp() - bookSplit.startPaneWidth - bookSplit.foldWidth - halfMargin * 2,
            )

            fold.isTabletop -> Modifier.heightIn(
                max = (windowSize.height - fold.bounds.bottom).toDp() - halfMargin * 2,
            )

            else -> Modifier
        }
    }
}

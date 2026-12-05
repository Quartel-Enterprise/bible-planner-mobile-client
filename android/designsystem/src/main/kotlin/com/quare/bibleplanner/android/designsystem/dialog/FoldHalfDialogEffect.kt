package com.quare.bibleplanner.android.designsystem.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.DialogWindowProvider
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.fold.rememberActivityWindowSize
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit

/*
 * Why: over a folded window a dialog takes one half, so its text and buttons never lie across the hinge. A dialog
 * window is centered, and its position is an offset from that center: here, the distance from the window's center
 * to the center of the half after the hinge (open like a book) or of the half lying flat (standing half open).
 * Call it from inside the dialog's content, where the hosting window is the dialog's own.
 */
@Composable
fun FoldHalfDialogEffect() {
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    val fold = LocalWindowFold.current
    val windowSize = rememberActivityWindowSize()
    val bookSplit = rememberFoldPaneSplit(windowWidthPx = windowSize.width)
    val layoutDirection = LocalLayoutDirection.current
    val offset = remember(fold, windowSize, bookSplit, layoutDirection) {
        when {
            fold == null -> IntOffset.Zero

            bookSplit != null -> {
                val halfCenter = if (layoutDirection == LayoutDirection.Ltr) {
                    (fold.bounds.right + windowSize.width) / 2
                } else {
                    fold.bounds.left / 2
                }
                IntOffset(
                    x = halfCenter - windowSize.width / 2,
                    y = 0,
                )
            }

            fold.isTabletop -> IntOffset(
                x = 0,
                y = (fold.bounds.bottom + windowSize.height) / 2 - windowSize.height / 2,
            )

            else -> IntOffset.Zero
        }
    }
    DisposableEffect(dialogWindow, offset) {
        dialogWindow?.takeIf { window ->
            window.attributes.x != offset.x || window.attributes.y != offset.y
        }?.let { window ->
            window.attributes = window.attributes.apply {
                x = offset.x
                y = offset.y
            }
        }
        onDispose {}
    }
}

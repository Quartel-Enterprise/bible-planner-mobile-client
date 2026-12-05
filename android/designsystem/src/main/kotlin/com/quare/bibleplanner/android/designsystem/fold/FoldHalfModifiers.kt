package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider

private val dialogHalfMargin = 24.dp

/*
 * Why: over a folded window a bottom sheet takes one half, so nothing to read or tap lies across the hinge. The
 * padding covers the other half and the hinge: open like a book the sheet is centered in the half after the hinge,
 * and standing half open it is left the height of the half lying flat. With the keyboard up that half has no room
 * left for a text field, so the sheet may grow over the hinge again. It reads the keyboard, so it is composed where
 * it is applied, inside the sheet's own window.
 */
fun Modifier.foldHalfSheet(): Modifier = composed {
    val half = rememberWindowFoldHalf() ?: return@composed Modifier
    val isKeyboardShown = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    if (half.isLyingFlat && isKeyboardShown) {
        Modifier
    } else {
        Modifier.padding(
            start = half.startInset,
            top = half.topInset,
        )
    }
}

/*
 * Why: over a folded window a dialog takes one half, so its text and buttons never lie across the hinge. A dialog
 * window is centered and its position is an offset from that center, here the one to the half's center. Open like
 * a book the dialog is also kept no wider than the half. Its height is left alone: a dialog taller than the half
 * lying flat reaches over the hinge instead of losing its last lines, and so does one with the keyboard up. It is
 * composed where it is applied, inside the dialog, where the hosting window is the dialog's own.
 */
fun Modifier.foldHalfDialog(): Modifier = composed {
    val half = rememberWindowFoldHalf() ?: return@composed Modifier
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    val isKeyboardShown = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val offset = if (half.isLyingFlat && isKeyboardShown) IntOffset.Zero else half.centerOffset
    DisposableEffect(dialogWindow, offset) {
        dialogWindow?.let { window ->
            window.attributes = window.attributes.apply {
                x = offset.x
                y = offset.y
            }
        }
        onDispose {}
    }
    if (half.isLyingFlat) Modifier else Modifier.widthIn(max = half.width - dialogHalfMargin * 2)
}

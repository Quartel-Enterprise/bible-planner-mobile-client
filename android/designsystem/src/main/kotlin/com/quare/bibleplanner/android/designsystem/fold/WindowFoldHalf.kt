package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/*
 * Why: the half of a folded window that a sheet or a dialog takes. Open like a book it is the one after the hinge,
 * and startInset covers the first half and the hinge. Standing half open it is the one lying flat, and topInset
 * covers the upright half and the hinge. centerOffset is the distance, in pixels, from the window's center to the
 * half's center.
 */
data class WindowFoldHalf(
    val startInset: Dp,
    val topInset: Dp,
    val width: Dp,
    val centerOffset: IntOffset,
    val isLyingFlat: Boolean,
)

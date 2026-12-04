package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.ui.unit.IntRect

data class WindowFold(
    val bounds: IntRect,
    val orientation: WindowFoldOrientation,
    val isHalfOpened: Boolean,
) {
    val isTabletop: Boolean
        get() = orientation == WindowFoldOrientation.HORIZONTAL && isHalfOpened
}

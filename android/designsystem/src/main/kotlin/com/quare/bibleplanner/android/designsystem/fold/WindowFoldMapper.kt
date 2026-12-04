package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.ui.unit.IntRect
import androidx.window.layout.FoldingFeature

internal fun FoldingFeature.toWindowFold(): WindowFold = WindowFold(
    bounds = IntRect(
        left = bounds.left,
        top = bounds.top,
        right = bounds.right,
        bottom = bounds.bottom,
    ),
    orientation = if (orientation == FoldingFeature.Orientation.VERTICAL) {
        WindowFoldOrientation.VERTICAL
    } else {
        WindowFoldOrientation.HORIZONTAL
    },
    isHalfOpened = state == FoldingFeature.State.HALF_OPENED,
)

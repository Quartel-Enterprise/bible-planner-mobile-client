package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.ui.unit.Dp

// Why: the start pane ends where a vertical hinge starts, and the end pane begins after the hinge's own width.
data class WindowFoldPaneSplit(
    val startPaneWidth: Dp,
    val foldWidth: Dp,
)

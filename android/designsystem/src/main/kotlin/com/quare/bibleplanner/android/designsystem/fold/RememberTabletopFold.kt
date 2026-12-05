package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Why: the width from which a folded window is laid out around its hinge, one value for every screen and the root.
val foldLayoutMinWidth: Dp = 600.dp

// Why: a flip phone folds like a laptop too, but is too narrow for a layout of columns in each half.
@Composable
fun rememberTabletopFold(minWindowWidth: Dp): WindowFold? {
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width
            .toDp()
    }
    return LocalWindowFold.current?.takeIf { fold -> fold.isTabletop && windowWidth >= minWindowWidth }
}

package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp

// Why: a flip phone folds like a laptop too, but is too narrow for a layout of columns in each half.
@Composable
fun rememberTabletopFold(minWindowWidth: Dp): WindowFold? {
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width
            .toDp()
    }
    return LocalWindowFold.current?.takeIf { fold -> fold.isTabletop && windowWidth >= minWindowWidth }
}

package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.runtime.compositionLocalOf

/*
 * Why: the root and the main screen read the fold and hand it down, so the rail, a tab's panes and a screen opened
 * over them switch to a foldable's layout in the same frame instead of each waiting for its own first reading. Null
 * with no fold in the window, and outside those hosts.
 */
val LocalWindowFold = compositionLocalOf<WindowFold?> { null }

package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.runtime.compositionLocalOf

/*
 * Why: the main screen reads the fold once and hands it to its tabs, so the rail and a tab's panes switch to a
 * foldable's layout in the same frame instead of each waiting for its own first reading. Null with no fold in the
 * window, and outside the main screen.
 */
val LocalWindowFold = compositionLocalOf<WindowFold?> { null }

package com.quare.bibleplanner.android.designsystem.layout

import androidx.compose.runtime.compositionLocalOf

/*
 * Why: on a wide window a list keeps showing while the item picked from it opens in a panel beside it. The root
 * navigation draws the two together and tells each side through these: the screen in the panel that it is one (it
 * closes instead of going back, and keeps one column), and the list which item is open and how to close it before
 * opening another, so the back stack never holds two.
 */
val LocalIsInSidePanel = compositionLocalOf { false }
val LocalSidePanelItemId = compositionLocalOf<String?> { null }
val LocalCloseSidePanel = compositionLocalOf<(() -> Unit)?> { null }

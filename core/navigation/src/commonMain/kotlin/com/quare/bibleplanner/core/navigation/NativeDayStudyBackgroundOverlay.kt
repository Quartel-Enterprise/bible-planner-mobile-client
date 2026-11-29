package com.quare.bibleplanner.core.navigation

import androidx.compose.runtime.Composable

/*
 * Why: on iOS the card that follows the day studies generating in the background is drawn in SwiftUI
 * (docs/architecture/native-ui-migration.md) over the shared root, so an app binds this to draw it there, and null
 * keeps the shared overlay.
 */
fun interface NativeDayStudyBackgroundOverlay {
    @Composable
    fun Content()
}

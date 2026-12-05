package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/*
 * Why: a sheet or a dialog already is the surface step a row uses on the page, so its rows and their icon tiles
 * each go one step up. Kept here so every sheet picks the same pair.
 */
object SegmentedListDefaults {
    val sheetRowColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainer

    val sheetIconTileColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHighest
}

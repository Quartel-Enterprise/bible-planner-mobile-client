package com.quare.bibleplanner.feature.daystudy.presentation.component

/*
 * Why: where the card of the day studies generating in the background sits, in dp, shared by the Compose overlay and
 * the iOS one that hosts the SwiftUI card, so both place it alike. Plain numbers, since Compose types stay internal.
 */
object DayStudyBackgroundCardLayout {
    const val WIDE_CARD_WIDTH_DP = 392
    const val WIDE_EDGE_PADDING_DP = 24
    const val NARROW_HORIZONTAL_PADDING_DP = 12
    const val NARROW_BOTTOM_PADDING_DP = 24
}

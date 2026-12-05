package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.layout.LocalIsWideLayout

private val wideReaderMinWidth = 520.dp
private val singleBarMinWidth = 600.dp

/*
 * Why: with the chapter study beside it the reader gets only part of a wide window; below wideReaderMinWidth (what
 * the wide header needs) it uses the phone layout. A reader alone from singleBarMinWidth (a tablet or an unfolded
 * foldable held upright) has room for every control in the top bar, so it drops the bottom bar there too, unless
 * the reading ruler is on: only the phone layout draws its band, and such a window had it before this rule.
 */
@Composable
internal fun ReaderWidthLayout(
    isRulerEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints {
        val hasRoomForSingleBar = maxWidth >= singleBarMinWidth && !isRulerEnabled
        val isWide = hasRoomForSingleBar || (LocalIsWideLayout.current && maxWidth >= wideReaderMinWidth)
        CompositionLocalProvider(LocalIsWideLayout provides isWide) {
            content()
        }
    }
}

package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.layout.LocalIsWideLayout

private val wideReaderMinWidth = 520.dp
private val singleBarMinHeight = 480.dp

/*
 * Why: with the chapter study beside it the reader gets only part of a wide window; below wideReaderMinWidth (what
 * the wide header needs) it uses the phone layout. A reader alone from foldLayoutMinWidth (a small tablet or an
 * unfolded foldable held upright) has room for every control in the top bar, so it drops the bottom bar there too.
 * Not in a short window (a phone on its side), where the phone layout's hiding bars give the text the whole height,
 * and not with the reading ruler on: only the phone layout draws its band, and such a window had it before.
 */
@Composable
internal fun ReaderWidthLayout(
    isRulerEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints {
        val hasRoomForSingleBar = maxWidth >= foldLayoutMinWidth &&
            maxHeight >= singleBarMinHeight &&
            !isRulerEnabled
        val isWide = hasRoomForSingleBar || (LocalIsWideLayout.current && maxWidth >= wideReaderMinWidth)
        CompositionLocalProvider(LocalIsWideLayout provides isWide) {
            content()
        }
    }
}

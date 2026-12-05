package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.layout.LocalIsWideLayout
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

@Composable
internal fun ReadContent(
    state: ReadUiState,
    listening: ReadListeningUiState,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    // Why: there is nothing to read aloud until the chapter text is downloaded.
    val shownListening = if (state.content is ReadContentUiState.Success) {
        listening
    } else {
        listening.copy(isAvailable = false)
    }
    // Why: turning the ruler on, a posture or a width change swaps the layout, which must keep the reading position.
    val listState = rememberLazyListState()
    // Why: the tabletop layout has no room for the reading ruler's band, which only the phone layout draws.
    val tabletopFold = rememberTabletopFold(minWindowWidth = foldLayoutMinWidth)
        .takeUnless { state.settings.isRulerEnabled }
    if (tabletopFold != null) {
        ReadTabletopScreen(
            state = state,
            listening = shownListening,
            listState = listState,
            fold = tabletopFold,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
        )
    } else if (LocalIsWideLayout.current) {
        ReadWideScreen(
            state = state,
            listening = shownListening,
            listState = listState,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
        )
    } else {
        ReadNarrowScreen(
            state = state,
            listening = shownListening,
            listState = listState,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
        )
    }
}

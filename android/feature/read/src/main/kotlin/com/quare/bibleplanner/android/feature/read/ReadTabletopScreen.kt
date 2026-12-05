package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.android.designsystem.insets.asStable
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.DayReadingCompleteBanner
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ChapterStudyEntrySource
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

/*
 * Why: standing like a laptop, the upper half is the one the reader looks at and the lower one lies under the
 * hands, so Scripture takes the whole upper half and every control (back, version, appearance, study, the chapter
 * toolbar, the read pill and the mini player) goes below the hinge, where nothing has to slide away on scroll.
 */
@Composable
internal fun ReadTabletopScreen(
    state: ReadUiState,
    listening: ReadListeningUiState,
    listState: LazyListState,
    fold: WindowFold,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    val density = LocalDensity.current
    val systemBarInsets = WindowInsets.systemBars.asStable()
    val topInset = systemBarInsets.asPaddingValues().calculateTopPadding()
    // Why: the reader fills the window, so the fold's window pixels only lack the top inset this screen pads by.
    val upperHalfHeight = (with(density) { fold.bounds.top.toDp() } - topInset).coerceAtLeast(0.dp)
    val listBindings = observeReadListBindings(
        state = state,
        listening = listening,
        listState = listState,
        onEvent = onEvent,
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(systemBarInsets),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ReadColumnContent(
                state = state,
                listening = listening,
                listState = listState,
                listBindings = listBindings,
                // Why: vertical reading acts on the chapter in view, which the toolbar under the hinge can't name.
                isListenShortcutShown = state.settings.isVerticalReadingEnabled,
                onEvent = onEvent,
                onListeningEvent = onListeningEvent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(upperHalfHeight),
            )
            Spacer(modifier = Modifier.height(with(density) { fold.bounds.height.toDp() }))
            ReadTabletopControlsPane(
                state = state,
                listening = listening,
                onEvent = onEvent,
                onListeningEvent = onListeningEvent,
                modifier = Modifier.weight(1f),
            )
        }
        state.dayCompletionBanner?.let { day ->
            DayReadingCompleteBanner(
                day = day,
                onDismissRequest = { onEvent(ReadUiEvent.OnDayCompletionBannerDismissed) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = readBannerMaxWidth)
                    .padding(
                        horizontal = 24.dp,
                        vertical = 20.dp,
                    ),
            )
        }
    }
}

@Composable
private fun ReadTabletopControlsPane(
    state: ReadUiState,
    listening: ReadListeningUiState,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val header = state.header
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            space = 12.dp,
            alignment = Alignment.CenterVertically,
        ),
    ) {
        listening.player?.let { player ->
            ListeningMiniPlayerCard(
                player = player,
                onEvent = onListeningEvent,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReadBackButton(onClick = { onEvent(ReadUiEvent.OnArrowBackClick) })
            BibleVersionChip(
                versionName = header.versionAbbreviation,
                onClick = { onEvent(ReadUiEvent.ManageBibleVersions) },
            )
            // Why: the pill studies the opened chapter; vertical reading scrolls past it and has the card per chapter.
            if (!state.settings.isVerticalReadingEnabled) {
                ChapterStudyPill(
                    isLoading = state.isOpeningChapterStudy,
                    onClick = {
                        onEvent(
                            ReadUiEvent.OnChapterStudyClick(
                                bookId = header.bookId,
                                chapterNumber = header.chapterNumber,
                                source = ChapterStudyEntrySource.TOP_BAR,
                            ),
                        )
                    },
                )
            }
            ReaderAppearanceButton(onClick = { onEvent(ReadUiEvent.OnAppearanceClick) })
        }
        // Why: vertical reading has no single chapter to act on, and each chapter ends with its own read pill.
        if (!state.settings.isVerticalReadingEnabled) {
            ReadChapterControlsRow(
                header = header,
                listening = listening,
                onEvent = onEvent,
                onListeningEvent = onListeningEvent,
            )
        }
    }
}

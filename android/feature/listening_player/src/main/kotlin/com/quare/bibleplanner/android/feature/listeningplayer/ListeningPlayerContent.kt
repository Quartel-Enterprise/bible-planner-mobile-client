package com.quare.bibleplanner.android.feature.listeningplayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.sheet.SheetExitAnimationEffect
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiState

private val horizontalPadding = 20.dp
private val bottomPadding = 24.dp
private val sectionSpacing = 8.dp
private const val SETTINGS_COUNT = 4
private val speedCardShape = createSegmentedListItemShape(
    index = 0,
    count = SETTINGS_COUNT,
)
private val sleepTimerCardShape = createSegmentedListItemShape(
    index = 1,
    count = SETTINGS_COUNT,
)
private val autoNextCardShape = createSegmentedListItemShape(
    index = 2,
    count = SETTINGS_COUNT,
)
private val wordHighlightCardShape = createSegmentedListItemShape(
    index = 3,
    count = SETTINGS_COUNT,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListeningPlayerContent(
    uiState: ChapterListeningPlayerUiState,
    onEvent: (ChapterListeningPlayerUiEvent) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetCloseGuard = rememberSheetCloseGuard()
    val lastPlayer = remember { LastPlayer() }
    // Why: the session ends before the sheet slides out, and an emptied sheet would collapse while it leaves.
    val shownPlayer = uiState.player?.also { player -> lastPlayer.player = player } ?: lastPlayer.player
    SheetExitAnimationEffect(
        animateOut = sheetState::hide,
        animateBackIn = sheetState::show,
    )
    ModalBottomSheet(
        onDismissRequest = { sheetCloseGuard.close { onEvent(ChapterListeningPlayerUiEvent.OnDismiss) } },
        sheetState = sheetState,
        sheetGesturesEnabled = !sheetCloseGuard.isClosing,
    ) {
        Column(
            modifier = Modifier
                .blockPointerInput(isBlocked = sheetCloseGuard.isClosing)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    bottom = bottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing),
        ) {
            shownPlayer?.let { player ->
                ListeningPlayerHeader(player = player)
                ListeningPlayerBodyContent(
                    uiState = uiState,
                    player = player,
                    onEvent = onEvent,
                )
            }
        }
    }
}

/*
 * Why: in the reading of today the caption says where the chapter stands in the day, which used to take a card of
 * its own; the version and the verse count are reference, so they sit in the footer.
 */
@Composable
private fun ListeningPlayerHeader(player: ListeningPlayerUiModel) {
    Column(modifier = Modifier.padding(bottom = sectionSpacing)) {
        Text(
            text = chapterTitle(player.chapter),
            style = MaterialTheme.typography.titleLarge,
        )
        player.dayProgress?.let { dayProgress ->
            Text(
                text = stringResource(
                    R.string.listening_player_day_caption,
                    stringResource(R.string.listening_player_day_title),
                    pluralStringResource(
                        R.plurals.listening_player_day_progress,
                        dayProgress.chapters.size,
                        dayProgress.currentIndex + 1,
                        dayProgress.chapters.size,
                    ),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ListeningPlayerFooter(player: ListeningPlayerUiModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(
                R.string.listening_player_sheet_subtitle,
                player.versionAbbreviation,
                player.verseCount,
                player.total.toClockText(),
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        AiVoiceLabel()
    }
}

@Composable
private fun ListeningPlayerBodyContent(
    uiState: ChapterListeningPlayerUiState,
    player: ListeningPlayerUiModel,
    onEvent: (ChapterListeningPlayerUiEvent) -> Unit,
) {
    val statusCardRequester = remember { BringIntoViewRequester() }
    val unavailableCopy = player.status.toUnavailableCopy()
    val hasStatusCard = player.status == ListeningStatusModel.NEXT_LOCKED || unavailableCopy != null
    LaunchedEffect(player.status) {
        // Why: the sheet scrolls, so a card inserted at the top while the user is scrolled down would stay out of sight.
        if (hasStatusCard) statusCardRequester.bringIntoView()
    }
    if (hasStatusCard) {
        Box(modifier = Modifier.fillMaxWidth().bringIntoViewRequester(statusCardRequester)) {
            if (player.status == ListeningStatusModel.NEXT_LOCKED) {
                LockedCard(
                    player = player,
                    onEvent = onEvent,
                )
            }
            unavailableCopy?.let { copy ->
                UnavailableCard(
                    player = player,
                    copy = copy,
                    onEvent = onEvent,
                )
            }
        }
    }
    CurrentVerseCard(
        player = player,
        isWordHighlightEnabled = uiState.isWordHighlightEnabled,
    )
    ProgressSection(
        player = player,
        onEvent = onEvent,
    )
    ControlsRow(
        uiState = uiState,
        player = player,
        onEvent = onEvent,
    )
    // Why: the four preferences read as one group, a hair apart, like every list of the redesign.
    Column(verticalArrangement = Arrangement.spacedBy(segmentedListGap)) {
        SpeedCard(
            speed = uiState.speed,
            speedOptions = uiState.speedOptions,
            shape = speedCardShape,
            onEvent = onEvent,
        )
        SleepTimerCard(
            sleepTimer = uiState.sleepTimer,
            shape = sleepTimerCardShape,
            onEvent = onEvent,
        )
        AutoNextCard(
            uiState = uiState,
            shape = autoNextCardShape,
            onEvent = onEvent,
        )
        WordHighlightCard(
            isEnabled = uiState.isWordHighlightEnabled,
            shape = wordHighlightCardShape,
            onEvent = onEvent,
        )
    }
    ListeningPlayerFooter(player = player)
}

// Why: a plain holder, since the kept player only feeds the exit animation and must not trigger a composition.
private class LastPlayer {
    var player: ListeningPlayerUiModel? = null
}

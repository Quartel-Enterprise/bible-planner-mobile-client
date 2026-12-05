package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomAppBarScrollBehavior
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.insets.asStable
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningEntrySource
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadHeaderUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import kotlin.math.roundToInt

private val barHeight = 64.dp
private val readPillCorner = 20.dp
private val singleRowMinWidth = 300.dp

/*
 * Why: a floating toolbar holds the chapter's secondary controls (previous, listen, next) and the read pill stands
 * beside it as the one filled action, instead of sharing a bottom app bar with them. The bar still slides away on
 * scroll: its height follows the scroll behavior's offset, as BottomAppBar's does, so the text gets the room back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadBottomBar(
    header: ReadHeaderUiModel,
    scrollBehavior: BottomAppBarScrollBehavior,
    listening: ReadListeningUiState,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val state = scrollBehavior.state
                val heightOffsetLimit = -placeable.height.toFloat()
                if (state.heightOffsetLimit != heightOffsetLimit) {
                    // Why: the pill wrapping or unwrapping changes the height, and a hidden bar must stay hidden.
                    val collapsedFraction = state.collapsedFraction
                    state.heightOffsetLimit = heightOffsetLimit
                    state.heightOffset = collapsedFraction * heightOffsetLimit
                }
                val height = (placeable.height + state.heightOffset).roundToInt().coerceAtLeast(0)
                layout(
                    width = placeable.width,
                    height = height,
                ) {
                    placeable.place(
                        x = 0,
                        y = 0,
                    )
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        ReadChapterControlsRow(
            header = header,
            listening = listening,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars.asStable())
                .padding(
                    horizontal = 16.dp,
                    vertical = 8.dp,
                ),
        )
    }
}

/*
 * Why: the toolbar and the read pill stay on one row, so the bar keeps its height when the pill's label changes
 * between "Mark as Read" and "Read": on a phone too narrow for the whole label the pill takes what is left and
 * its label goes to two lines. Only a pane too narrow for any label (the reader beside a study panel) drops the
 * pill below the toolbar.
 */
@Composable
internal fun ReadChapterControlsRow(
    header: ReadHeaderUiModel,
    listening: ReadListeningUiState,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val toolbar: @Composable () -> Unit = {
        ChapterToolbarRow(
            header = header,
            listening = listening,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
        )
    }
    val pill: @Composable (Modifier) -> Unit = { pillModifier ->
        ReadStatusPill(
            modifier = pillModifier.heightIn(min = barHeight),
            isRead = header.isChapterRead,
            shape = RoundedCornerShape(readPillCorner),
            onClick = {
                onEvent(
                    ReadUiEvent.ToggleReadStatus(
                        bookId = header.bookId,
                        chapterNumber = header.chapterNumber,
                    ),
                )
            },
        )
    }
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (maxWidth >= singleRowMinWidth) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                toolbar()
                pill(
                    Modifier.weight(
                        weight = 1f,
                        fill = false,
                    ),
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                toolbar()
                pill(Modifier)
            }
        }
    }
}

@Composable
private fun ChapterToolbarRow(
    header: ReadHeaderUiModel,
    listening: ReadListeningUiState,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier
                .height(barHeight)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChapterNavigationButton(
                suggestion = header.navigationSuggestions.previous,
                isNext = false,
                onClick = onEvent,
            )
            if (listening.isAvailable) {
                val chapter = ChapterLocationModel(
                    bookId = header.bookId,
                    chapterNumber = header.chapterNumber,
                )
                val player = listening.player?.takeIf { it.chapter == chapter }
                ListenToggleButton(
                    isActive = player != null,
                    isPlaying = player?.status == ListeningStatusModel.PLAYING,
                    onClick = {
                        onListeningEvent(
                            ReadListeningUiEvent.OnListenClick(
                                chapter = chapter,
                                source = ListeningEntrySource.BOTTOM_BAR,
                            ),
                        )
                    },
                )
            }
            ChapterNavigationButton(
                suggestion = header.navigationSuggestions.next,
                isNext = true,
                onClick = onEvent,
            )
        }
    }
}

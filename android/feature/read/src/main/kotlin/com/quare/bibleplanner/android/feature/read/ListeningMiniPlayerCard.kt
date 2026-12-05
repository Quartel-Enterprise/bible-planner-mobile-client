package com.quare.bibleplanner.android.feature.read

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.toClockText

private val rowMinHeight = 48.dp
private val cardCorner = 20.dp
private val progressHeight = 3.dp
private val leadingSize = 44.dp
private val contentMaxWidth = 640.dp
private val noticeLeadingMinWidth = 340.dp

@Composable
internal fun ListeningMiniPlayerCard(
    player: ListeningPlayerUiModel,
    onEvent: (ReadListeningUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(targetValue = player.progress)
    // Why: a card floating over the text like the toolbar below it, not a bar across the screen.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 4.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth(),
            shape = RoundedCornerShape(cardCorner),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(
                    start = 12.dp,
                    end = 6.dp,
                    top = 8.dp,
                    bottom = 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                /*
                 * Why: a notice (interrupted, locked, unavailable) is not playing anything to show progress of, but
                 * the line's room stays, because the reader reserves the card's height and the text would jump.
                 */
                if (player.status.isNotice()) {
                    Spacer(modifier = Modifier.height(progressHeight))
                } else {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 6.dp)
                            .height(progressHeight)
                            // Why: decoration, as the bar's strip was; the remaining time is already in the subtitle.
                            .clearAndSetSemantics {},
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
                BoxWithConstraints {
                    MiniPlayerRow(
                        player = player,
                        isLeadingShown = maxWidth >= noticeLeadingMinWidth,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

private fun ListeningStatusModel.isNotice(): Boolean = toUnavailableCopy() != null ||
    this == ListeningStatusModel.INTERRUPTED ||
    this == ListeningStatusModel.NEXT_LOCKED

@Composable
private fun MiniPlayerRow(
    player: ListeningPlayerUiModel,
    isLeadingShown: Boolean,
    onEvent: (ReadListeningUiEvent) -> Unit,
) {
    Row(
        modifier = Modifier.heightIn(min = rowMinHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val unavailableCopy = player.status.toUnavailableCopy()
        when {
            unavailableCopy != null -> UnavailableContent(
                player = player,
                copy = unavailableCopy,
                isLeadingShown = isLeadingShown,
                onEvent = onEvent,
            )

            player.status == ListeningStatusModel.PREPARING -> PreparingContent(
                player = player,
                onEvent = onEvent,
            )

            player.status == ListeningStatusModel.INTERRUPTED -> InterruptedContent(
                player = player,
                onEvent = onEvent,
            )

            player.status == ListeningStatusModel.NEXT_LOCKED -> LockedContent(
                player = player,
                isLeadingShown = isLeadingShown,
                onEvent = onEvent,
            )

            else -> PlaybackContent(
                player = player,
                onEvent = onEvent,
            )
        }
        IconButton(onClick = { onEvent(ReadListeningUiEvent.OnCloseClick) }) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.read_listening_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RowScope.PlaybackContent(
    player: ListeningPlayerUiModel,
    onEvent: (ReadListeningUiEvent) -> Unit,
) {
    val isPlaying = player.status == ListeningStatusModel.PLAYING
    FilledTonalIconButton(
        modifier = Modifier.size(leadingSize),
        onClick = { onEvent(ReadListeningUiEvent.OnPlayPauseClick) },
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(
                if (isPlaying) R.string.read_listening_pause else R.string.read_listening_play,
            ),
        )
    }
    val dayProgress = player.dayProgress
    val subtitle = when {
        player.status == ListeningStatusModel.FINISHED -> stringResource(R.string.read_listening_mini_finished)

        // Why: a chapter moved to while paused loads only once played, so it has no length to show yet.
        player.verseCount == 0 -> stringResource(R.string.read_listening_mini_not_loaded)

        dayProgress != null -> stringResource(
            R.string.read_listening_mini_day,
            dayProgress.currentIndex + 1,
            dayProgress.chapters.size,
            player.remaining.toClockText(),
        )

        isPlaying -> stringResource(
            R.string.read_listening_mini_playing,
            player.versionAbbreviation,
            player.remaining.toClockText(),
        )

        else -> stringResource(R.string.read_listening_mini_paused, player.remaining.toClockText())
    }
    PlayerTitleColumn(
        title = verseReference(
            chapter = player.chapter,
            verseNumber = player.verseNumber,
        ),
        subtitle = subtitle,
        isAnimating = isPlaying,
        onEvent = onEvent,
    )
    IconButton(onClick = { onEvent(ReadListeningUiEvent.OnNextVerseClick) }) {
        Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.read_listening_next_verse),
        )
    }
}

@Composable
private fun RowScope.PreparingContent(
    player: ListeningPlayerUiModel,
    onEvent: (ReadListeningUiEvent) -> Unit,
) {
    LeadingBox {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.5.dp,
        )
    }
    PlayerTitleColumn(
        title = stringResource(R.string.read_listening_preparing),
        subtitle = "${chapterTitle(player.chapter)} · ${player.versionAbbreviation}",
        isAnimating = null,
        onEvent = onEvent,
    )
}

@Composable
private fun RowScope.UnavailableContent(
    player: ListeningPlayerUiModel,
    copy: ListeningUnavailableCopy,
    isLeadingShown: Boolean,
    onEvent: (ReadListeningUiEvent) -> Unit,
) {
    // Why: on a narrow phone the icon gives its room to the message when an action button sits beside it.
    if (isLeadingShown || copy.action == null) LeadingIcon(imageVector = copy.icon)
    PlayerTitleColumn(
        title = stringResource(copy.title, player.versionAbbreviation),
        subtitle = stringResource(copy.body),
        isAnimating = null,
        onEvent = onEvent,
    )
    copy.action?.let { action ->
        FilledTonalButton(
            onClick = { onEvent(ReadListeningUiEvent.OnUnavailableActionClick) },
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Text(text = stringResource(action))
        }
    }
}

@Composable
private fun RowScope.InterruptedContent(
    player: ListeningPlayerUiModel,
    onEvent: (ReadListeningUiEvent) -> Unit,
) {
    FilledTonalIconButton(
        modifier = Modifier.size(leadingSize),
        onClick = { onEvent(ReadListeningUiEvent.OnPlayPauseClick) },
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.read_listening_play),
        )
    }
    PlayerTitleColumn(
        title = stringResource(R.string.read_listening_interrupted_title),
        subtitle = stringResource(
            R.string.read_listening_paused_at,
            verseReference(
                chapter = player.chapter,
                verseNumber = player.verseNumber,
            ),
        ),
        isAnimating = null,
        onEvent = onEvent,
    )
    FilledTonalButton(
        onClick = { onEvent(ReadListeningUiEvent.OnPlayPauseClick) },
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Text(text = stringResource(R.string.read_listening_resume))
    }
}

@Composable
private fun RowScope.LockedContent(
    player: ListeningPlayerUiModel,
    isLeadingShown: Boolean,
    onEvent: (ReadListeningUiEvent) -> Unit,
) {
    val lockedChapter = player.lockedChapter ?: player.chapter
    if (isLeadingShown) LeadingIcon(imageVector = Icons.Rounded.Lock)
    PlayerTitleColumn(
        title = stringResource(R.string.read_listening_locked_title, chapterTitle(lockedChapter)),
        subtitle = stringResource(R.string.read_listening_locked_body),
        isAnimating = null,
        onEvent = onEvent,
    )
    FilledTonalButton(
        onClick = { onEvent(ReadListeningUiEvent.OnUnlockNextClick) },
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Text(text = stringResource(R.string.read_listening_unlock))
    }
}

// Why: the mini player's states stay neutral, so a notice never looks like the reader's main action.
@Composable
private fun LeadingBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(leadingSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun LeadingIcon(imageVector: ImageVector) {
    LeadingBox {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RowScope.PlayerTitleColumn(
    title: String,
    subtitle: String,
    isAnimating: Boolean?,
    onEvent: (ReadListeningUiEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onEvent(ReadListeningUiEvent.OnMiniPlayerClick) }
            .padding(
                horizontal = 6.dp,
                vertical = 4.dp,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            isAnimating?.let { ListeningEqualizerIndicator(isAnimating = it) }
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

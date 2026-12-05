package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.books.util.verseReferenceLabel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionsModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent

private val pillMaxWidth = 280.dp
private val chapterCardMinHeight = 48.dp

/*
 * Why: at the end of the text the next step is the decision, and by then the bottom bar has slid away, so the read
 * pill is repeated there with the neighbouring chapters named below it. Vertical reading already has the next
 * chapter below, so there the pill stands alone.
 */
@Composable
internal fun ChapterEndNavigationRow(
    suggestions: ReadNavigationSuggestionsModel?,
    isRead: Boolean,
    onReadClick: () -> Unit,
    onEvent: (ReadUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ReadStatusPill(
            modifier = Modifier
                .widthIn(max = pillMaxWidth)
                .fillMaxWidth(),
            isRead = isRead,
            onClick = onReadClick,
        )
        suggestions?.let {
            // Why: a name that wraps makes its card taller, and the one beside it follows.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ChapterEndCard(
                    suggestion = it.previous,
                    isNext = false,
                    onEvent = onEvent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                ChapterEndCard(
                    suggestion = it.next,
                    isNext = true,
                    onEvent = onEvent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

// Why: the first and the last chapter keep the empty half, so the remaining card doesn't change sides.
@Composable
private fun ChapterEndCard(
    suggestion: ReadNavigationSuggestionModel?,
    isNext: Boolean,
    onEvent: (ReadUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (suggestion == null) {
        Spacer(modifier = modifier)
        return
    }
    Surface(
        onClick = { onEvent(ReadUiEvent.OnNavigationSuggestionClick(suggestion)) },
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .heightIn(min = chapterCardMinHeight)
                .padding(
                    horizontal = 14.dp,
                    vertical = 4.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isNext) ChapterEndArrowIcon(isNext = false)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (isNext) Alignment.End else Alignment.Start,
            ) {
                Text(
                    text = stringResource(if (isNext) R.string.read_next_chapter else R.string.read_previous_chapter),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = verseReferenceLabel(
                        bookId = suggestion.bookId,
                        chapterNumber = suggestion.chapterNumber,
                        verseNumbers = emptyList(),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = if (isNext) TextAlign.End else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isNext) ChapterEndArrowIcon(isNext = true)
        }
    }
}

@Composable
private fun ChapterEndArrowIcon(isNext: Boolean) {
    Icon(
        imageVector = if (isNext) Icons.AutoMirrored.Rounded.ArrowForward else Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

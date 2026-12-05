package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.books.util.verseReferenceLabel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent

private val buttonSize = 48.dp

/*
 * Why: the toolbar has no room for the chapter's name, so the arrow says it to screen readers. It keeps its slot
 * when there is no suggestion, so the buttons beside it don't shift on the first or the last chapter.
 */
@Composable
internal fun ChapterNavigationButton(
    suggestion: ReadNavigationSuggestionModel?,
    isNext: Boolean,
    onClick: (ReadUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (suggestion == null) {
        Spacer(modifier = modifier.size(buttonSize))
        return
    }
    val chapterLabel = verseReferenceLabel(
        bookId = suggestion.bookId,
        chapterNumber = suggestion.chapterNumber,
        verseNumbers = emptyList(),
    )
    IconButton(
        modifier = modifier.size(buttonSize),
        onClick = { onClick(ReadUiEvent.OnNavigationSuggestionClick(suggestion)) },
    ) {
        Icon(
            imageVector = getChapterArrowIcon(isNext),
            contentDescription = stringResource(
                if (isNext) R.string.read_next_chapter_named else R.string.read_previous_chapter_named,
                chapterLabel,
            ),
        )
    }
}

internal fun getChapterArrowIcon(isNext: Boolean): ImageVector =
    if (isNext) Icons.AutoMirrored.Rounded.ArrowForward else Icons.AutoMirrored.Rounded.ArrowBack

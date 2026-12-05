package com.quare.bibleplanner.feature.bookdetails.fixture

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState

/**
 * Psalms, half read, with the synopsis open, for the shared screen's UI tests. The README shots
 * render the native screen from a copy of this fixture in :android:feature:book_details.
 */
private const val BOOK_CHAPTERS = 150
private const val READ_CHAPTERS = 76

internal fun bookDetailsUiState(): BookDetailsUiState.Success = BookDetailsUiState.Success(
    id = BookId.PSA,
    chapters = (1..BOOK_CHAPTERS).map { number ->
        BookChapterModel(
            number = number,
            verses = emptyList(),
            isRead = number <= READ_CHAPTERS,
            readUpdatedAt = null,
        )
    },
    progress = READ_CHAPTERS.toFloat() / BOOK_CHAPTERS,
    readChaptersCount = READ_CHAPTERS,
    totalChaptersCount = BOOK_CHAPTERS,
    readPercentage = READ_CHAPTERS * 100 / BOOK_CHAPTERS,
    areAllChaptersRead = false,
    isFavorite = true,
    bookGroup = BookGroup.WisdomBooks,
    isSynopsisExpanded = true,
    isConfirmingUnmarkAll = false,
)

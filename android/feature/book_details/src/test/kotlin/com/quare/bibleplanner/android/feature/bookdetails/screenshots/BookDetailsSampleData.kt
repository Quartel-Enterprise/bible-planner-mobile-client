package com.quare.bibleplanner.android.feature.bookdetails.screenshots

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState

// A copy of the shared book details fixture (feature/book_details commonTest), which this module's tests
// can't see; the shared one stays for the shared screen's UI tests until it is deleted.

/**
 * Psalms, half read, with the synopsis open. The book is picked for its 150 chapters: on the
 * landscape shot the grid fills its whole column, where a short book leaves the bottom half of the
 * tablet empty.
 */
private const val BOOK_CHAPTERS = 150
private const val READ_CHAPTERS = 76

internal fun sampleBookDetailsUiState(): BookDetailsUiState.Success = BookDetailsUiState.Success(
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
)

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState

/*
 * Why: the mapping of BookDetailsPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun BookDetailsUiState.toJs(): JsBookDetailsState? = when (this) {
    BookDetailsUiState.Loading -> null

    is BookDetailsUiState.Success -> JsBookDetailsState(
        bookId = id.name,
        groupKey = bookGroup.key,
        chapters = chapters
            .map { chapter ->
                JsBookChapter(
                    number = chapter.number,
                    isRead = chapter.isRead,
                )
            }.toTypedArray(),
        progress = progress.toDouble(),
        readPercentage = readPercentage,
        readChaptersCount = readChaptersCount,
        totalChaptersCount = totalChaptersCount,
        areAllChaptersRead = areAllChaptersRead,
        isFavorite = isFavorite,
        isSynopsisExpanded = isSynopsisExpanded,
        isConfirmingUnmarkAll = isConfirmingUnmarkAll,
    )
}

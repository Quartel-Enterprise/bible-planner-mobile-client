package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterOption
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookGroupPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState

/*
 * Why: the mapping of BooksPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there). Until the app content fills the books table (the first load, or
 * offline before it can), Success has no book at all, which the web shows as loading rather than as a search or filter
 * that matched nothing.
 */
internal fun BooksUiState.toJs(): JsBooksState? = when (this) {
    BooksUiState.Loading -> null
    is BooksUiState.Success -> if (books.isEmpty()) null else toJsState()
}

private fun BooksUiState.Success.toJsState(): JsBooksState = JsBooksState(
    testament = selectedTestamentFilter.toJsKey(),
    searchQuery = searchQuery,
    showsTestamentToggle = shouldShowTestamentToggle,
    groups = visibleGroups.map { it.toJs() }.toTypedArray(),
    filteredBooks = filteredBooks.toJs(),
    filters = filterOptions.map { it.toJs() }.toTypedArray(),
    sortOrder = sortOrder?.toJsKey(),
    layout = layoutFormat.toJsKey(),
)

private fun BookGroupPresentationModel.toJs(): JsBookGroup = JsBookGroup(
    key = group.key,
    testament = group.testament.toJsKey(),
    books = books.toJs(),
)

private fun List<BookPresentationModel>.toJs(): Array<JsBook> = map { book ->
    JsBook(
        id = book.id.name,
        name = book.name,
        chapterProgressText = book.chapterProgressText,
        progress = book.progress.toDouble(),
        percentageText = book.percentageText,
        isCompleted = book.isCompleted,
        isFavorite = book.isFavorite,
    )
}.toTypedArray()

private fun BookFilterOption.toJs(): JsBookFilter = JsBookFilter(
    type = type.toJsKey(),
    isSelected = isSelected,
)

internal fun BookTestament.toJsKey(): String = when (this) {
    BookTestament.OldTestament -> "old"
    BookTestament.NewTestament -> "new"
}

internal fun BookTestamentFilter.toJsKey(): String = testament?.toJsKey() ?: "all"

internal fun BookFilterType.toJsKey(): String = when (this) {
    BookFilterType.OnlyRead -> "only_read"
    BookFilterType.OnlyUnread -> "only_unread"
    BookFilterType.Favorites -> "favorites"
}

internal fun BookSortOrder.toJsKey(): String = when (this) {
    BookSortOrder.AlphabeticalAscending -> "alphabetical_ascending"
    BookSortOrder.AlphabeticalDescending -> "alphabetical_descending"
}

internal fun BookLayoutFormat.toJsKey(): String = when (this) {
    BookLayoutFormat.List -> "list"
    BookLayoutFormat.Grid -> "grid"
}

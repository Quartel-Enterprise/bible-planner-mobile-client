package com.quare.bibleplanner.android.feature.books

import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel

/*
 * Why: on a wide screen the list has two columns, so its rows don't stretch, and it reads down the first column and
 * then down the second, like a printed index. The grid lays its cells out row by row, so the books come out
 * interleaved: each row holds the next book of either column.
 */
internal fun createBookColumnPlacements(
    books: List<BookPresentationModel>,
    columnCount: Int,
): List<BookColumnPlacement> {
    if (columnCount <= 1) {
        return books.mapIndexed { index, book ->
            BookColumnPlacement(
                book = book,
                indexInColumn = index,
                columnSize = books.size,
            )
        }
    }
    val columns = books.chunked(size = ((books.size + columnCount - 1) / columnCount).coerceAtLeast(1))
    val rowCount = columns.firstOrNull()?.size ?: 0
    return (0 until rowCount).flatMap { rowIndex ->
        columns.mapNotNull { column ->
            column.getOrNull(rowIndex)?.let { book ->
                BookColumnPlacement(
                    book = book,
                    indexInColumn = rowIndex,
                    columnSize = column.size,
                )
            }
        }
    }
}

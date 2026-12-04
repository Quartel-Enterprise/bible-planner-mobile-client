package com.quare.bibleplanner.android.feature.books

import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel

/*
 * Why: on a wide screen the list has two columns, so its rows don't stretch, and it reads down the first column and
 * then down the second, like a printed index. The grid lays its cells out row by row, so the books come out
 * interleaved: each row holds the next book of every column. The first columns take the books left over, so no
 * column is more than one book shorter than another.
 */
internal fun createBookColumnPlacements(
    books: List<BookPresentationModel>,
    columnCount: Int,
): List<BookColumnPlacement> {
    val usedColumnCount = columnCount.coerceAtLeast(1)
    val shortColumnSize = books.size / usedColumnCount
    val longColumnCount = books.size % usedColumnCount
    val columnSizes = List(usedColumnCount) { column -> shortColumnSize + if (column < longColumnCount) 1 else 0 }
    val columnStarts = columnSizes.runningFold(0, Int::plus)
    return (0 until (columnSizes.maxOrNull() ?: 0)).flatMap { rowIndex ->
        columnSizes.indices.mapNotNull { column ->
            val readingIndex = columnStarts[column] + rowIndex
            books.getOrNull(readingIndex)?.takeIf { rowIndex < columnSizes[column] }?.let { book ->
                BookColumnPlacement(
                    book = book,
                    readingIndex = readingIndex,
                    indexInColumn = rowIndex,
                    columnSize = columnSizes[column],
                )
            }
        }
    }
}

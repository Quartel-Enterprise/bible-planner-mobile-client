package com.quare.bibleplanner.android.feature.books

import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel

internal data class BookColumnPlacement(
    val book: BookPresentationModel,
    val readingIndex: Int,
    val indexInColumn: Int,
    val columnSize: Int,
)

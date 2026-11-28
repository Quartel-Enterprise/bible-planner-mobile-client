package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.model.book.BookId

// Why: reads the 66 book names from the shared resources; a seam so the tests can count and delay the reads.
internal fun interface LoadBookNames {
    suspend operator fun invoke(): Map<BookId, String>
}

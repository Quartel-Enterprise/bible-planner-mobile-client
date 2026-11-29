package com.quare.bibleplanner.feature.chapterstudy.presentation.viewmodel

import com.quare.bibleplanner.core.model.book.BookId

// Why: reads the chapter's localized reference ("Genesis 3") from the shared resources; a seam for the tests.
internal fun interface LoadChapterLabel {
    suspend operator fun invoke(
        bookId: BookId,
        chapterNumber: Int,
    ): String
}

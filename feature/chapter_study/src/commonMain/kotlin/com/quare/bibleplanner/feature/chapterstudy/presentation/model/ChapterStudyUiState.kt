package com.quare.bibleplanner.feature.chapterstudy.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.platform.Platform

data class ChapterStudyUiState(
    val bookId: BookId,
    val chapterNumber: Int,
    /*
     * Why: the chapter's localized reference ("Genesis 3"), resolved here so a UI that can't read the shared resources
     * at once (SwiftUI) never shows the chapter without its book; null until it loads, or when it fails.
     */
    val chapterLabel: String?,
    val platform: Platform,
    val content: ChapterStudyContentUiState,
)

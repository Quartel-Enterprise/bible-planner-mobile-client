package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionsModel
import software.quare.loadable.Loadable

data class ReadHeaderUiModel(
    val bookId: BookId,
    val chapterNumber: Int,
    val isChapterRead: Boolean,
    val navigationSuggestions: ReadNavigationSuggestionsModel,
    val versionAbbreviation: Loadable<String>,
) {
    // Why: Loadable comes from a library the Shared framework doesn't export, so SwiftUI reads the loaded value here.
    val loadedVersionAbbreviation: String?
        get() = (versionAbbreviation as? Loadable.Loaded)?.value
}

package com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model

import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor

data class VerseSelectionUiState(
    val chapter: ChapterRef,
    val verseNumbers: List<Int>,
    val customColors: List<HighlightColor.Custom>,
    val activeColor: HighlightColor?,
    val isSelectionSaved: Boolean,
    val note: SelectionNoteUiModel?,
    val customColorPicker: CustomColorUiModel?,
    val isProUser: Boolean,
) {
    // Why: the SwiftUI panel builds its reference ("Genesis 3:1-2") from this, as the Compose one does.
    val verseNumbersLabel: String
        get() = verseNumbers.toVerseNumbersLabel()
}

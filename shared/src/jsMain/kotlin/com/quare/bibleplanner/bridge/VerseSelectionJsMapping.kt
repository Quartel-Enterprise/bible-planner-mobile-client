package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiState

/*
 * Why: the mapping of VerseSelectionPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun VerseSelectionUiState.toJs(): JsVerseSelectionState = JsVerseSelectionState(
    bookId = chapter.bookId.name,
    chapterNumber = chapter.chapterNumber,
    verseNumbers = verseNumbersLabel,
    presets = PresetHighlightColor.entries
        .map { preset ->
            JsHighlightPreset(
                key = preset.key,
                isLocked = preset.requiresPro && !isProUser,
            )
        }.toTypedArray(),
    customColors = customColors.map(HighlightColor::toJs).toTypedArray(),
    activeColorKey = activeColor?.key,
    isSelectionSaved = isSelectionSaved,
    hasNote = note != null,
    customColorPicker = customColorPicker?.let { picker ->
        JsCustomColorPicker(
            hue = picker.hue,
            lightness = picker.lightness,
        )
    },
    isProUser = isProUser,
)

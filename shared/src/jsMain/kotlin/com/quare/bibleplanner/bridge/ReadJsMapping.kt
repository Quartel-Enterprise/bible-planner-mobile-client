package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.VerseFocusUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import software.quare.loadable.Loadable

/*
 * Why: the mapping of ReadPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun ReadUiState.toJs(): JsReadState = JsReadState(
    bookId = header.bookId.name,
    chapterNumber = header.chapterNumber,
    isChapterRead = header.isChapterRead,
    previous = header.navigationSuggestions.previous?.toJs(),
    next = header.navigationSuggestions.next?.toJs(),
    versionAbbreviation = (header.versionAbbreviation as? Loadable.Loaded)?.value,
    content = when (content) {
        ReadContentUiState.Loading -> "loading"
        is ReadContentUiState.Success -> "success"
        is ReadContentUiState.Error.Unknown -> "unknown_error"
        is ReadContentUiState.Error.ChapterNotFound -> "chapter_not_found"
    },
    chapters = (content as? ReadContentUiState.Success)
        ?.chapters
        .orEmpty()
        .map { chapter -> chapter.toJs() }
        .toTypedArray(),
    missingChapter = (content as? ReadContentUiState.Error.ChapterNotFound)?.toJs(),
    settings = settings.toJs(),
    isLoadingPreviousChapter = isLoadingPreviousChapter,
    isLoadingNextChapter = isLoadingNextChapter,
    verseFocus = verseFocus?.toJs(),
    isOpeningChapterStudy = isOpeningChapterStudy,
)

private fun ReadNavigationSuggestionModel.toJs(): JsReadChapterLink = JsReadChapterLink(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
)

private fun ReadChapterUiModel.toJs(): JsReadChapter = JsReadChapter(
    bookId = chapter.bookId.name,
    chapterNumber = chapter.chapterNumber,
    isRead = isRead,
    verses = verses.map { verse -> verse.toJs() }.toTypedArray(),
)

private fun VerseUiModel.toJs(): JsReadVerse = JsReadVerse(
    number = number,
    heading = heading,
    text = text,
    highlight = highlightColor?.key,
    hasNoteIcon = noteMark?.position?.hasIcon == true,
    isSelected = isSelected,
)

private fun ReadContentUiState.Error.ChapterNotFound.toJs(): JsReadMissingChapter = JsReadMissingChapter(
    versionName = selectedBibleVersionName,
    downloadStatus = when (downloadStatus) {
        DownloadStatusModel.NotStarted -> "not_started"
        is DownloadStatusModel.InProgress.Downloading -> "downloading"
        is DownloadStatusModel.InProgress.Paused -> "paused"
        DownloadStatusModel.Downloaded -> "downloaded"
    },
    progress = (downloadStatus as? DownloadStatusModel.InProgress)?.progress?.toDouble() ?: 0.0,
    versionSizeInBytes = versionSizeInBytes?.toDouble(),
)

private fun ReaderSettingsModel.toJs(): JsReaderSettings = JsReaderSettings(
    fontSize = fontSizeSp.toDouble(),
    font = font.name,
    isVerticalReadingEnabled = isVerticalReadingEnabled,
    isNoteIconEnabled = isNoteIconEnabled,
)

private fun VerseFocusUiModel.toJs(): JsReadVerseFocus = JsReadVerseFocus(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
    verseNumbers = verseNumbers.toTypedArray(),
)

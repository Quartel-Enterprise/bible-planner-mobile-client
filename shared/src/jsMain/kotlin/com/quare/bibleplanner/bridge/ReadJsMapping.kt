package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.book.ChapterRef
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
 *
 * React.memo skips a chapter or verse whose props keep their identity, so a chapter the new state didn't change keeps
 * the JS object it was mapped to (by its ChapterRef, since vertical reading adds chapters above), a changed chapter
 * keeps its unchanged verses' objects, and the settings keep theirs. Only the current state's chapters stay cached, so
 * the cache never grows past what the screen shows.
 */
internal class ReadJsMapper {
    private var cachedChapters: Map<ChapterRef, Pair<ReadChapterUiModel, JsReadChapter>> = emptyMap()
    private var cachedSettings: Pair<ReaderSettingsModel, JsReaderSettings>? = null

    fun map(state: ReadUiState): JsReadState {
        val chapters = (state.content as? ReadContentUiState.Success)
            ?.chapters
            .orEmpty()
            .map { chapter -> chapter to mapChapter(chapter) }
        cachedChapters = chapters.associateBy { (chapter, _) -> chapter.chapter }
        return state.toJs(
            chapters = chapters.map { (_, jsChapter) -> jsChapter }.toTypedArray(),
            settings = mapSettings(state.settings),
        )
    }

    private fun mapChapter(chapter: ReadChapterUiModel): JsReadChapter {
        val (cachedModel, cachedJs) = cachedChapters[chapter.chapter] ?: return chapter.toJs()
        if (cachedModel == chapter) return cachedJs
        val cachedVerses = cachedModel.verses
            .zip(cachedJs.verses)
            .associateBy { (verse, _) -> verse.number }
        return chapter.toJs { verse ->
            cachedVerses[verse.number]?.takeIf { (cachedVerse, _) -> cachedVerse == verse }?.second ?: verse.toJs()
        }
    }

    private fun mapSettings(settings: ReaderSettingsModel): JsReaderSettings {
        val cached = cachedSettings
        if (cached != null && cached.first == settings) return cached.second
        return settings.toJs().also { jsSettings -> cachedSettings = settings to jsSettings }
    }
}

private fun ReadUiState.toJs(
    chapters: Array<JsReadChapter>,
    settings: JsReaderSettings,
): JsReadState = JsReadState(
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
    chapters = chapters,
    missingChapter = (content as? ReadContentUiState.Error.ChapterNotFound)?.toJs(),
    settings = settings,
    isLoadingPreviousChapter = isLoadingPreviousChapter,
    isLoadingNextChapter = isLoadingNextChapter,
    verseFocus = verseFocus?.toJs(),
    isOpeningChapterStudy = isOpeningChapterStudy,
)

private fun ReadNavigationSuggestionModel.toJs(): JsReadChapterLink = JsReadChapterLink(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
)

private fun ReadChapterUiModel.toJs(
    mapVerse: (VerseUiModel) -> JsReadVerse = { verse -> verse.toJs() },
): JsReadChapter = JsReadChapter(
    bookId = chapter.bookId.name,
    chapterNumber = chapter.chapterNumber,
    isRead = isRead,
    verses = verses.map(mapVerse).toTypedArray(),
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

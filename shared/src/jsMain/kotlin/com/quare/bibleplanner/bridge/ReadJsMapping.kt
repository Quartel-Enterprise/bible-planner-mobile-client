package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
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
 * React.memo skips a chapter or verse whose props keep their identity, so a verse whose mapped values didn't change
 * keeps the JS object it was mapped to, a chapter keeps its object while its read state and every verse object stay the
 * same (found by its ChapterRef, since vertical reading adds chapters above), and the settings keep theirs. Comparing
 * the mapped values rather than the Kotlin models ignores what the web doesn't draw (the ruler, a note's id). Only the
 * current state's chapters stay cached, so the cache never grows past what the screen shows.
 */
internal class ReadJsMapper {
    private var cachedChapters: Map<ChapterRef, JsReadChapter> = emptyMap()
    private var cachedSettings: JsReaderSettings? = null

    fun map(state: ReadUiState): JsReadState {
        val chapters = (state.content as? ReadContentUiState.Success)
            ?.chapters
            .orEmpty()
            .map { chapter -> chapter.chapter to mapChapter(chapter) }
        cachedChapters = chapters.toMap()
        return state.toJs(
            chapters = chapters.map { (_, jsChapter) -> jsChapter }.toTypedArray(),
            settings = mapSettings(state.settings),
        )
    }

    private fun mapChapter(chapter: ReadChapterUiModel): JsReadChapter {
        val cached = cachedChapters[chapter.chapter] ?: return chapter.toJs()
        val cachedVerses = cached.verses.associateBy { verse -> verse.number }
        val verses = chapter.verses
            .map { verse ->
                val mapped = verse.toJs()
                cachedVerses[verse.number]?.takeIf { cachedVerse -> cachedVerse.hasSameValues(mapped) } ?: mapped
            }.toTypedArray()
        val isUnchanged = cached.isRead == chapter.isRead &&
            cached.verses.size == verses.size &&
            cached.verses.indices.all { index -> cached.verses[index] === verses[index] }
        return if (isUnchanged) cached else chapter.toJs(verses)
    }

    private fun mapSettings(settings: ReaderSettingsModel): JsReaderSettings {
        val mapped = settings.toJs()
        val cached = cachedSettings
        if (cached != null && cached.hasSameValues(mapped)) return cached
        cachedSettings = mapped
        return mapped
    }
}

private fun JsReadVerse.hasSameValues(other: JsReadVerse): Boolean = number == other.number &&
    heading == other.heading &&
    text == other.text &&
    highlight == other.highlight &&
    hasNoteIcon == other.hasNoteIcon &&
    isSelected == other.isSelected

private fun JsReaderSettings.hasSameValues(other: JsReaderSettings): Boolean = fontSize == other.fontSize &&
    font == other.font &&
    isVerticalReadingEnabled == other.isVerticalReadingEnabled &&
    isNoteIconEnabled == other.isNoteIconEnabled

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
    studyBadges = chapterStudyBadges.map { it.toJs() }.toTypedArray(),
)

private fun ReadChapterStudyBadgeUiModel.toJs(): JsReadStudyBadge {
    val (kind, freeLeft) = when (val badge = badge) {
        ChapterStudyBadgeModel.Generated -> "generated" to 0
        ChapterStudyBadgeModel.Pro -> "pro" to 0
        is ChapterStudyBadgeModel.Free -> "free" to badge.remaining
    }
    return JsReadStudyBadge(
        bookId = chapter.bookId.name,
        chapterNumber = chapter.chapterNumber,
        kind = kind,
        freeLeft = freeLeft,
    )
}

private fun ReadNavigationSuggestionModel.toJs(): JsReadChapterLink = JsReadChapterLink(
    bookId = bookId.name,
    chapterNumber = chapterNumber,
)

private fun ReadChapterUiModel.toJs(
    verses: Array<JsReadVerse> = this.verses.map(VerseUiModel::toJs).toTypedArray(),
): JsReadChapter = JsReadChapter(
    bookId = chapter.bookId.name,
    chapterNumber = chapter.chapterNumber,
    isRead = isRead,
    verses = verses,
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

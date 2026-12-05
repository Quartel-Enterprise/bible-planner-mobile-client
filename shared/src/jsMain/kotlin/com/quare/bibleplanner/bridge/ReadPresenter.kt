@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.presentation.ReadViewModel
import com.quare.bibleplanner.feature.read.presentation.model.ChapterStudyEntrySource
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReaderMoreOption
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the reader's arguments, bookId being the BookId name ("GEN"). The presenter takes this object back, so
 * TypeScript never builds a route the ViewModel would fail to read.
 */
class JsReadRoute internal constructor(
    internal val route: ReadNavRoute,
) {
    val bookId: String get() = route.bookId
    val chapterNumber: Int get() = route.chapterNumber
}

/*
 * Why: TypeScript can't use the sealed ReadContentUiState, a Loadable or a Kotlin List, so the reader crosses as plain
 * values. bookId and chapterNumber are the route's chapter, which the bottom bar acts on. content is "loading",
 * "success" (chapters holds the text: one chapter, or several in vertical reading), "unknown_error" or
 * "chapter_not_found" (missingChapter says why). versionAbbreviation is null while the selected version loads.
 */
class JsReadState internal constructor(
    val bookId: String,
    val chapterNumber: Int,
    val isChapterRead: Boolean,
    val previous: JsReadChapterLink?,
    val next: JsReadChapterLink?,
    val versionAbbreviation: String?,
    val content: String,
    val chapters: Array<JsReadChapter>,
    val missingChapter: JsReadMissingChapter?,
    val settings: JsReaderSettings,
    val isLoadingPreviousChapter: Boolean,
    val isLoadingNextChapter: Boolean,
    val verseFocus: JsReadVerseFocus?,
    val isOpeningChapterStudy: Boolean,
    val studyBadges: Array<JsReadStudyBadge>,
)

/*
 * Why: what the study entry of one chapter costs, which the card at that chapter's end shows: kind is "generated",
 * "pro" or "free" (freeLeft holds how many free analyses are left). The state lists the known ones of the chapter in
 * view and of the chapters around it; a chapter is left out whenever there is no badge to show: signed out and before
 * the quota arrives, but also after some failures, so a missing badge doesn't mean "still loading".
 */
class JsReadStudyBadge internal constructor(
    val bookId: String,
    val chapterNumber: Int,
    val kind: String,
    val freeLeft: Int,
)

class JsReadChapterLink internal constructor(
    val bookId: String,
    val chapterNumber: Int,
)

/*
 * Why: the screen sends a chapter's events by its bookId and chapterNumber, and a verse's by its number, so TypeScript
 * never builds a ChapterRef. Not by index: vertical reading adds chapters above, so an index React drew can name
 * another chapter in the ViewModel's newer state.
 */
class JsReadChapter internal constructor(
    val bookId: String,
    val chapterNumber: Int,
    val isRead: Boolean,
    val verses: Array<JsReadVerse>,
)

/*
 * Why: highlight is the HighlightColor key, a preset ("yellow") or a custom hue and lightness ("c:200:60"), null when
 * the verse isn't highlighted. hasNoteIcon is true on the first verse a note covers, where its icon goes. isSelected is
 * true while the verse is in the selection the verse selection panel acts on.
 */
class JsReadVerse internal constructor(
    val number: Int,
    val heading: String?,
    val text: String,
    val highlight: String?,
    val hasNoteIcon: Boolean,
    val isSelected: Boolean,
)

/*
 * Why: the chapter isn't in the selected version on this device. downloadStatus is "not_started", "downloading",
 * "paused" or "downloaded", progress the download's share from 0 to 1, and versionSizeInBytes null when unknown.
 */
class JsReadMissingChapter internal constructor(
    val versionName: String,
    val downloadStatus: String,
    val progress: Double,
    val versionSizeInBytes: Double?,
)

// Why: fontSize is in sp, which the web draws as CSS pixels; font is the ReaderFont name ("LORA").
class JsReaderSettings internal constructor(
    val fontSize: Double,
    val font: String,
    val isVerticalReadingEnabled: Boolean,
    val isNoteIconEnabled: Boolean,
)

// Why: the verses a note or study link opened the reader on, which the screen scrolls to once and then reports.
class JsReadVerseFocus internal constructor(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: Array<Int>,
)

/*
 * Why: the JS analogue of NativeViewModels.createRead(route): React reaches the reader's ViewModel through this
 * presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). The ViewModel
 * navigates through the shared back stack (the chapters around, the appearance sheet, the Bible versions, the chapter
 * study, a verse note, the verse selection panel), which NavigationPresenter draws. The web never reports a wide
 * layout, so the chapter study opens as a screen of its own.
 */
class ReadPresenter(
    route: JsReadRoute,
) {
    private val holder = ViewModelHolder(ReadViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    private val mapper = ReadJsMapper()

    private val state: ReadUiState
        get() = holder.viewModel.uiState.value

    fun observeState(onChange: (JsReadState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(mapper.map(state)) }
        return JsWatch(watch::cancel)
    }

    fun handleBackClick() {
        send(ReadUiEvent.OnArrowBackClick)
    }

    // Why: the error says what its retry does, as on the other platforms' error content.
    fun handleRetryClick() {
        val error = state.content as? ReadContentUiState.Error.Unknown ?: return
        send(error.errorUiEvent)
    }

    fun handleReadToggle() {
        send(
            ReadUiEvent.ToggleReadStatus(
                bookId = state.header.bookId,
                chapterNumber = state.header.chapterNumber,
            ),
        )
    }

    // Why: a chapter or verse the state no longer shows (a stale render) is ignored, here and below.
    fun handleChapterReadToggle(
        bookId: String,
        chapterNumber: Int,
    ) {
        val chapter = findChapter(bookId, chapterNumber)?.chapter ?: return
        send(
            ReadUiEvent.ToggleReadStatus(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
            ),
        )
    }

    fun handlePreviousClick() {
        val previous = state.header.navigationSuggestions.previous ?: return
        navigateTo(previous)
    }

    fun handleNextClick() {
        val next = state.header.navigationSuggestions.next ?: return
        navigateTo(next)
    }

    fun handleAppearanceClick() {
        send(ReadUiEvent.OnAppearanceClick)
    }

    fun handleBibleVersionClick() {
        send(ReadUiEvent.ManageBibleVersions)
    }

    fun handleMoreOptionsClick() {
        send(ReadUiEvent.OnMoreOptionsClick)
    }

    // Why: option is a ReaderMoreOption's key; one this app doesn't know (a newer web build) is ignored.
    fun handleMoreOptionSelect(option: String) {
        val selected = ReaderMoreOption.entries.firstOrNull { it.key == option } ?: return
        send(ReadUiEvent.OnMoreOptionSelect(selected))
    }

    fun handleDownloadClick() {
        send(ReadUiEvent.OnDownloadSelectedVersionClick)
    }

    // Why: the header's study button acts on the chapter at the top of the text, the card on the chapter it ends.
    fun handleChapterStudyClick(
        bookId: String,
        chapterNumber: Int,
        isFromChapterEnd: Boolean,
    ) {
        val chapter = findChapter(bookId, chapterNumber)?.chapter ?: return
        send(
            ReadUiEvent.OnChapterStudyClick(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
                source = if (isFromChapterEnd) ChapterStudyEntrySource.CHAPTER_END else ChapterStudyEntrySource.TOP_BAR,
            ),
        )
    }

    fun handleNoteClick(
        bookId: String,
        chapterNumber: Int,
        verseNumber: Int,
    ) {
        val chapter = findChapter(bookId, chapterNumber) ?: return
        val noteMark = chapter.verses.firstOrNull { verse -> verse.number == verseNumber }?.noteMark ?: return
        send(
            ReadUiEvent.OnNoteIconClick(
                chapter = chapter.chapter,
                noteMark = noteMark,
            ),
        )
    }

    // Why: adds the verse to the selection or takes it out; the ViewModel opens the selection panel, or closes it.
    fun handleVerseClick(
        bookId: String,
        chapterNumber: Int,
        verseNumber: Int,
    ) {
        val chapter = findChapter(bookId, chapterNumber) ?: return
        if (chapter.verses.none { verse -> verse.number == verseNumber }) return
        send(
            ReadUiEvent.OnVerseClick(
                chapter = chapter.chapter,
                verseNumber = verseNumber,
            ),
        )
    }

    fun handleVisibleChapterChange(
        bookId: String,
        chapterNumber: Int,
    ) {
        val chapter = findChapter(bookId, chapterNumber)?.chapter ?: return
        send(
            ReadUiEvent.OnVisibleChapterChanged(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
            ),
        )
    }

    fun handleReachedStart() {
        send(ReadUiEvent.OnReachedStart)
    }

    fun handleReachedEnd() {
        send(ReadUiEvent.OnReachedEnd)
    }

    fun handleVerseFocusShown() {
        send(ReadUiEvent.OnVerseFocusShown)
    }

    fun dispose() {
        holder.clear()
    }

    private fun navigateTo(suggestion: ReadNavigationSuggestionModel) {
        send(ReadUiEvent.OnNavigationSuggestionClick(suggestion))
    }

    private fun findChapter(
        bookId: String,
        chapterNumber: Int,
    ): ReadChapterUiModel? = (state.content as? ReadContentUiState.Success)?.chapters?.firstOrNull { chapter ->
        chapter.chapter.bookId.name == bookId && chapter.chapter.chapterNumber == chapterNumber
    }

    private fun send(event: ReadUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

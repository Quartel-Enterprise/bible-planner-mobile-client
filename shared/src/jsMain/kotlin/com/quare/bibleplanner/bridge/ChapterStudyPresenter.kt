@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyContentUiState
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiEvent
import com.quare.bibleplanner.feature.chapterstudy.presentation.viewmodel.ChapterStudyViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the chapter study's arguments, bookId being the BookId name ("GEN"). The presenter takes this object back, so
 * TypeScript never builds a route the ViewModel would fail to read.
 */
class JsChapterStudyRoute internal constructor(
    internal val route: ChapterStudyNavRoute,
) {
    val bookId: String get() = route.bookId
    val chapterNumber: Int get() = route.chapterNumber
}

/*
 * Why: TypeScript can't use the sealed ChapterStudyContentUiState, so the study crosses as plain values. content is
 * "loading", "not_generated" (hero holds the quota and lock), "generating" (currentPhaseIndex is the ChapterStudyPhase
 * being worked on, its count once every phase is done), "failed" (isOffline says why) or "loaded" (study holds it).
 */
class JsChapterStudyState internal constructor(
    val bookId: String,
    val chapterNumber: Int,
    val content: String,
    val hero: JsStudyHero?,
    val currentPhaseIndex: Int,
    val isOffline: Boolean,
    val study: JsChapterStudy?,
)

class JsChapterStudy internal constructor(
    val summary: String,
    val context: String,
    val outline: Array<JsChapterStudyOutlineSection>,
    val peopleAndPlaces: Array<String>,
    val keyVerse: JsChapterStudyKeyVerse?,
    val crossReferences: Array<JsChapterStudyCrossReference>,
    val reflectionQuestions: Array<String>,
)

// Why: verses is the section's verses as the other UIs write them ("1-5").
class JsChapterStudyOutlineSection internal constructor(
    val verses: String,
    val title: String,
)

// Why: text is the verse in the selected Bible version, null when it couldn't be read; note may be blank.
class JsChapterStudyKeyVerse internal constructor(
    val verses: String,
    val note: String,
    val text: String?,
)

class JsChapterStudyCrossReference internal constructor(
    val bookId: String,
    val chapterNumber: Int,
    val verses: String,
)

/*
 * Why: the JS analogue of NativeViewModels.createChapterStudy(route): React reaches the chapter study's ViewModel
 * through this presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). The
 * ViewModel navigates through the shared back stack (the reader at a cross reference or an outline section, sharing,
 * the chat, the login warning, the study unlock and the paywall teaser). The web never reports a wide layout, so an
 * outline section goes back to the reader, as on a phone.
 */
class ChapterStudyPresenter(
    route: JsChapterStudyRoute,
) {
    private val holder = ViewModelHolder(ChapterStudyViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    private val loaded: ChapterStudyContentUiState.Loaded?
        get() = holder.viewModel.uiState.value.content as? ChapterStudyContentUiState.Loaded

    fun observeState(onChange: (JsChapterStudyState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun handleGenerateClick() {
        send(ChapterStudyUiEvent.OnGenerateClick)
    }

    fun handleRetryClick() {
        send(ChapterStudyUiEvent.OnRetryClick)
    }

    // Why: an index the loaded study doesn't have (a stale render) is ignored, here and below.
    fun handleOutlineSectionClick(index: Int) {
        val section = loaded?.study?.outline?.getOrNull(index) ?: return
        send(ChapterStudyUiEvent.OnOutlineSectionClick(section))
    }

    fun handleShareKeyVerseClick() {
        send(ChapterStudyUiEvent.OnShareKeyVerseClick)
    }

    fun handleCrossReferenceClick(index: Int) {
        val reference = loaded?.study?.crossReferences?.getOrNull(index) ?: return
        send(ChapterStudyUiEvent.OnCrossReferenceClick(reference))
    }

    fun handleAskAiClick() {
        send(ChapterStudyUiEvent.OnAskAiClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ChapterStudyUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

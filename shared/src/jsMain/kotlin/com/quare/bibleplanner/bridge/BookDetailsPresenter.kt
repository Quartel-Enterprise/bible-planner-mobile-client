@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.utils.toSynopsisResource
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import org.jetbrains.compose.resources.getString
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: bookId is the BookId name ("GEN"); the presenter takes this object back, so TypeScript never builds a route.
class JsBookDetailsRoute internal constructor(
    internal val route: BookDetailsNavRoute,
) {
    val bookId: String get() = route.bookId
}

/*
 * Why: TypeScript can't use the sealed BookDetailsUiState, a BookGroup or a Kotlin List, so the book crosses as plain
 * values: bookId is the BookId name and groupKey the BookGroup key, which loadBookNames() and loadBookTitles() name,
 * progress the read share from 0 to 1, and readPercentage the whole percentage the other UIs show.
 */
class JsBookDetailsState internal constructor(
    val bookId: String,
    val groupKey: String,
    val chapters: Array<JsBookChapter>,
    val progress: Double,
    val readPercentage: Int,
    val readChaptersCount: Int,
    val totalChaptersCount: Int,
    val areAllChaptersRead: Boolean,
    val isFavorite: Boolean,
    val isSynopsisExpanded: Boolean,
)

class JsBookChapter internal constructor(
    val number: Int,
    val isRead: Boolean,
)

/*
 * Why: the book details screen, a root route the Books tab opens. React reaches its ViewModel through this presenter,
 * which maps its state to exported types and clears its ViewModelHolder on dispose(). The ViewModel navigates through
 * the shared back stack itself (back, and a chapter opening the reader).
 */
class BookDetailsPresenter(
    private val route: JsBookDetailsRoute,
) {
    private val holder = ViewModelHolder(BookDetailsViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    // Why: null while the book loads.
    fun observeState(onChange: (JsBookDetailsState?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    /*
     * Why: the synopsis stays in the shared Compose resources with the book names until step 4 of the native UI
     * migration. A failed read logs and delivers an empty text, so the section stays without waiting forever.
     */
    fun loadSynopsis(onLoaded: (String) -> Unit): JsWatch = loadOnce(
        what = "synopsis of ${route.bookId}",
        read = { getString(BookId.valueOf(route.bookId).toSynopsisResource()) },
        fallback = { "" },
        onLoaded = onLoaded,
    )

    fun handleBack() {
        send(BookDetailsUiEvent.OnBackClick)
    }

    fun handleToggleFavorite() {
        send(BookDetailsUiEvent.OnToggleFavorite)
    }

    fun handleToggleSynopsis() {
        send(BookDetailsUiEvent.OnToggleSynopsisExpanded)
    }

    // Why: the web calls this for "Mark all as read" only; it asks before unmarking and then calls the confirm below.
    fun handleToggleAllChapters() {
        send(BookDetailsUiEvent.OnMarkAllReadClick)
    }

    /*
     * Why: the web asks before unmarking a finished book and calls this once the answer is yes. Its own event, so a book
     * a sync unfinished while the question stood is left alone instead of being marked read.
     */
    fun handleUnmarkAllConfirm() {
        send(BookDetailsUiEvent.OnUnmarkAllConfirm)
    }

    fun handleChapterClick(chapterNumber: Int) {
        send(BookDetailsUiEvent.OnChapterClick(chapterNumber))
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: BookDetailsUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

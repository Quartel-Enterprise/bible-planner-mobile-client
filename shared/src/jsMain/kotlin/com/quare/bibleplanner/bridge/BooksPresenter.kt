@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import com.quare.bibleplanner.feature.books.presentation.viewmodel.BooksViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed BooksUiState, a Kotlin List or an enum, so the books cross as plain values:
 * testament is "all", "old" or "new", sortOrder is "alphabetical_ascending", "alphabetical_descending" or null for
 * the canonical order, and layout is "list" or "grid". While a search, filter or sort is active,
 * showsTestamentToggle is false and the screen shows filteredBooks as one flat list instead of the groups.
 */
class JsBooksState internal constructor(
    val testament: String,
    val searchQuery: String,
    val showsTestamentToggle: Boolean,
    val groups: Array<JsBookGroup>,
    val filteredBooks: Array<JsBook>,
    val filters: Array<JsBookFilter>,
    val sortOrder: String?,
    val layout: String,
)

/*
 * Why: key is the group ("pentateuch", "gospels", "pauline_epistles"...), whose title loadBookTitles() gives, and
 * testament is "old" or "new".
 */
class JsBookGroup internal constructor(
    val key: String,
    val testament: String,
    val books: Array<JsBook>,
)

/*
 * Why: id is the BookId name ("GEN"), name is already localized by the ViewModel, progress is the read share from 0 to
 * 1, and the two texts are the ones every UI shows ("3 / 50", "6%").
 */
class JsBook internal constructor(
    val id: String,
    val name: String,
    val chapterProgressText: String,
    val progress: Double,
    val percentageText: String,
    val isCompleted: Boolean,
    val isFavorite: Boolean,
)

// Why: type is "only_read", "only_unread" or "favorites"; read and unread exclude each other.
class JsBookFilter internal constructor(
    val type: String,
    val isSelected: Boolean,
)

/*
 * Why: the JS analogue of NativeViewModels.createBooks(): React reaches the books' ViewModel through this presenter,
 * which maps its state to exported types and clears its ViewModelHolder on dispose(). Only the events the web screen
 * sends have a method: the testament menu is a segmented toggle on the web. Opening a book navigates through the shared
 * back stack, which NavigationPresenter draws.
 */
class BooksPresenter {
    private val holder = ViewModelHolder(BooksViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: null while the books load, and while the books table is still empty.
    fun observeState(onChange: (JsBooksState?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: a search, filter, sort, testament or layout change asks the screen to show the books from the top.
    fun observeScrollToTop(onScrollToTop: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                BooksUiAction.ScrollToTop -> onScrollToTop()
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleSearchQueryChange(query: String) {
        send(BooksUiEvent.OnSearchQueryChange(query))
    }

    fun handleClearSearch() {
        send(BooksUiEvent.OnClearSearch)
    }

    // Why: an unknown key is ignored rather than guessed, here and below, so a typo in TypeScript changes nothing.
    fun handleTestamentSelect(testament: String) {
        val filter = BookTestamentFilter.entries.find { it.toJsKey() == testament } ?: return
        send(BooksUiEvent.OnTestamentSelect(filter))
    }

    fun handleFilterToggle(filter: String) {
        val type = BookFilterType.entries.find { it.toJsKey() == filter } ?: return
        send(BooksUiEvent.OnToggleFilter(type))
    }

    // Why: the analytics of the filter menu, as Android reports its dropdown opening and closing.
    fun handleFilterMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) BooksUiEvent.OnToggleFilterMenu else BooksUiEvent.OnDismissFilterMenu)
    }

    // Why: a second pick of the selected order clears it, back to the canonical order, as the ViewModel decides.
    fun handleSortOrderSelect(sortOrder: String) {
        val order = BookSortOrder.entries.find { it.toJsKey() == sortOrder } ?: return
        send(BooksUiEvent.OnSortOrderSelect(order))
    }

    // Why: the web's view options menu holds the sort orders, so opening and closing it reports the sort menu's.
    fun handleSortMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) BooksUiEvent.OnToggleSortMenu else BooksUiEvent.OnDismissSortMenu)
    }

    fun handleLayoutSelect(layout: String) {
        val format = BookLayoutFormat.entries.find { it.toJsKey() == layout } ?: return
        send(BooksUiEvent.OnLayoutFormatSelect(format))
    }

    // Why: the event carries the book's presentation model, so the book is looked up in the state the screen shows.
    fun handleBookClick(bookId: String) {
        val state = holder.viewModel.uiState.value as? BooksUiState.Success ?: return
        val book = state.books.find { it.id.name == bookId } ?: return
        send(BooksUiEvent.OnBookClick(book))
    }

    fun handleFavoriteToggle(bookId: String) {
        val id = BookId.entries.find { it.name == bookId } ?: return
        send(BooksUiEvent.OnToggleFavorite(id))
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: BooksUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

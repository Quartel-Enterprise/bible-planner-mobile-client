package com.quare.bibleplanner.feature.books.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBooksScreenPreferencesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ToggleBookFavoriteUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.loginnudge.domain.usecase.RequestLoginNudgeIfNeeded
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.feature.books.presentation.mapper.BookCategorizationMapper
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterOption
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import com.quare.bibleplanner.feature.books.presentation.model.toAnalyticsValue
import com.quare.bibleplanner.ui.utils.observe
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import com.quare.bibleplanner.ui.utils.removeAccents
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class BooksViewModel internal constructor(
    private val booksRepository: BooksRepository,
    private val toggleBookFavorite: ToggleBookFavoriteUseCase,
    private val bookGroupMapper: BookGroupMapper,
    private val bookCategorizationMapper: BookCategorizationMapper,
    private val requestLoginNudgeIfNeeded: RequestLoginNudgeIfNeeded,
    private val navigator: Navigator,
    private val loadBookNames: LoadBookNames,
    trackEvent: TrackEvent,
    observeBooksScreenPreferences: ObserveBooksScreenPreferencesUseCase,
    getAppLanguageFlow: GetAppLanguageFlow,
) : TrackedViewModel<BooksUiEvent>(trackEvent) {
    val uiState: StateFlow<BooksUiState>
        field = MutableStateFlow<BooksUiState>(BooksUiState.Loading)

    val uiAction: SharedFlow<BooksUiAction>
        field = MutableSharedFlow<BooksUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<BooksUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<BooksUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private var allBooks: List<BookDataModel> = emptyList()
    private var bookNames: Map<BookId, String> = emptyMap()
    private var bookNamesJob: Job? = null

    init {
        observe(observeBooksScreenPreferences()) { result ->
            allBooks = result.books

            result.layoutFormat?.let { persistedFormat ->
                runCatching { BookLayoutFormat.valueOf(persistedFormat) }.getOrNull()?.let {
                    layoutFormat = it
                }
            }

            result.selectedTestament?.let { persistedTestament ->
                runCatching { BookTestamentFilter.valueOf(persistedTestament) }.getOrNull()?.let {
                    persistedTestamentValue = it
                }
            }

            if (bookNames.isEmpty() && allBooks.isNotEmpty()) {
                /*
                 * Why: a later emission while the names load would start another read of all 66; the one running
                 * draws the latest books when it ends.
                 */
                if (bookNamesJob?.isActive != true) reloadBookNames()
            } else {
                updateState()
            }
        }
        // Why: the names feed search and sort too, so an in-app language switch reloads them instead of mixing languages.
        observe(getAppLanguageFlow().distinctUntilChanged().drop(1)) {
            // Why: a read still running is in the old language, so it gives way to one in the new language.
            bookNamesJob?.cancel()
            reloadBookNames()
        }
    }

    private fun reloadBookNames() {
        bookNamesJob = viewModelScope.launch {
            bookNames = loadBookNames()
            updateState()
        }
    }

    private var activeFilterTypes: Set<BookFilterType> = emptySet()
    private var searchTrackJob: Job? = null
    private val searchTrackDebounceDelay: Duration = 1.seconds
    private var isFilterMenuVisible: Boolean = false
    private var isSortMenuVisible: Boolean = false
    private var isTestamentMenuVisible: Boolean = false
    private var sortOrder: BookSortOrder? = null
    private var layoutFormat: BookLayoutFormat = BookLayoutFormat.List
    private var persistedTestamentValue: BookTestamentFilter? = null

    override fun handleEvent(event: BooksUiEvent) {
        when (event) {
            is BooksUiEvent.OnSearchQueryChange -> {
                updateState(searchQuery = event.query)
                trackSearchUsed(event.query)
                viewModelScope.launch {
                    uiAction.emit(BooksUiAction.ScrollToTop)
                }
            }

            is BooksUiEvent.OnTestamentSelect -> onTestamentSelect(event.testamentFilter)

            is BooksUiEvent.OnToggleTestamentMenu -> {
                isTestamentMenuVisible = !isTestamentMenuVisible
                updateState()
            }

            is BooksUiEvent.OnDismissTestamentMenu -> {
                isTestamentMenuVisible = false
                updateState()
            }

            is BooksUiEvent.OnBookClick -> onBookClick(event.book)

            is BooksUiEvent.OnToggleFilter -> onToggleFilter(event.filterType)

            is BooksUiEvent.OnToggleFavorite -> {
                val book = (uiState.value as? BooksUiState.Success)?.books?.find { it.id == event.bookId }
                book?.let {
                    val isFavorite = !it.isFavorite
                    trackEvent(
                        name = AnalyticsEventNames.BOOK_FAVORITE_TOGGLED,
                        params = mapOf(
                            AnalyticsParams.BOOK_ID to event.bookId.name.lowercase(),
                            AnalyticsParams.IS_FAVORITE to isFavorite,
                            AnalyticsParams.SOURCE to SOURCE_BOOKS_LIST,
                        ),
                    )
                    viewModelScope.launch {
                        toggleBookFavorite(event.bookId, isFavorite)
                        requestLoginNudgeIfNeeded()
                    }
                }
            }

            is BooksUiEvent.OnToggleFilterMenu -> {
                isFilterMenuVisible = !isFilterMenuVisible
                updateState()
            }

            is BooksUiEvent.OnToggleSortMenu -> {
                isSortMenuVisible = !isSortMenuVisible
                updateState()
            }

            is BooksUiEvent.OnSortOrderSelect -> {
                sortOrder = if (sortOrder == event.sortOrder) null else event.sortOrder
                isSortMenuVisible = false
                updateState()
                sortOrder?.let { newSortOrder ->
                    trackEvent(
                        name = AnalyticsEventNames.BOOKS_SORT_CHANGED,
                        params = mapOf(AnalyticsParams.SORT_ORDER to newSortOrder.toAnalyticsValue()),
                    )
                }
                viewModelScope.launch {
                    uiAction.emit(BooksUiAction.ScrollToTop)
                }
            }

            is BooksUiEvent.OnDismissSortMenu -> {
                isSortMenuVisible = false
                updateState()
            }

            is BooksUiEvent.OnDismissFilterMenu -> {
                isFilterMenuVisible = false
                updateState()
            }

            is BooksUiEvent.OnClearSearch -> updateState(searchQuery = "")

            is BooksUiEvent.OnLayoutFormatSelect -> {
                layoutFormat = event.layoutFormat
                updateState()
                viewModelScope.launch {
                    booksRepository.setBookLayoutFormat(event.layoutFormat.name)
                    uiAction.emit(BooksUiAction.ScrollToTop)
                }
            }
        }
    }

    private fun onToggleFilter(filterType: BookFilterType) {
        activeFilterTypes = getActiveFilterTypes(filterType)
        isFilterMenuVisible = false
        updateState()
        trackEvent(
            name = AnalyticsEventNames.BOOKS_FILTER_TOGGLED,
            params = mapOf(
                AnalyticsParams.FILTER_TYPE to filterType.toAnalyticsValue(),
                AnalyticsParams.IS_ACTIVE to activeFilterTypes.contains(filterType),
            ),
        )
        viewModelScope.launch {
            uiAction.emit(BooksUiAction.ScrollToTop)
        }
    }

    private fun onTestamentSelect(testamentFilter: BookTestamentFilter) {
        isTestamentMenuVisible = false
        val isAlreadySelected = (uiState.value as? BooksUiState.Success)?.selectedTestamentFilter == testamentFilter
        if (isAlreadySelected) {
            updateState()
            return
        }
        persistedTestamentValue = testamentFilter
        updateState(selectedTestamentFilter = testamentFilter)
        trackEvent(
            name = AnalyticsEventNames.TESTAMENT_SWITCHED,
            params = mapOf(AnalyticsParams.TESTAMENT to testamentFilter.toAnalyticsValue()),
        )
        viewModelScope.launch {
            booksRepository.setSelectedTestament(testamentFilter.name)
            uiAction.emit(BooksUiAction.ScrollToTop)
        }
    }

    private fun trackSearchUsed(query: String) {
        searchTrackJob?.cancel()
        if (query.isBlank()) return
        searchTrackJob = viewModelScope.launch {
            delay(searchTrackDebounceDelay)
            trackEvent(
                name = AnalyticsEventNames.BOOKS_SEARCH_USED,
                params = mapOf(AnalyticsParams.QUERY_LENGTH to query.length),
            )
        }
    }

    private fun BookFilterType.toAnalyticsValue(): String = when (this) {
        BookFilterType.OnlyRead -> "only_read"
        BookFilterType.OnlyUnread -> "only_unread"
        BookFilterType.Favorites -> "favorites"
    }

    private fun BookSortOrder.toAnalyticsValue(): String = when (this) {
        BookSortOrder.AlphabeticalAscending -> "alphabetical_ascending"
        BookSortOrder.AlphabeticalDescending -> "alphabetical_descending"
    }

    private fun getActiveFilterTypes(filterType: BookFilterType): Set<BookFilterType> = when (filterType) {
        BookFilterType.OnlyRead -> {
            if (activeFilterTypes.contains(BookFilterType.OnlyRead)) {
                activeFilterTypes - BookFilterType.OnlyRead
            } else {
                (activeFilterTypes - BookFilterType.OnlyUnread) + BookFilterType.OnlyRead
            }
        }

        BookFilterType.OnlyUnread -> {
            if (activeFilterTypes.contains(BookFilterType.OnlyUnread)) {
                activeFilterTypes - BookFilterType.OnlyUnread
            } else {
                (activeFilterTypes - BookFilterType.OnlyRead) + BookFilterType.OnlyUnread
            }
        }

        BookFilterType.Favorites -> {
            if (activeFilterTypes.contains(BookFilterType.Favorites)) {
                activeFilterTypes - BookFilterType.Favorites
            } else {
                activeFilterTypes + BookFilterType.Favorites
            }
        }
    }

    private fun onBookClick(book: BookPresentationModel) {
        navigator.navigate(BookDetailsNavRoute(book.id.name))
    }

    private fun updateState(
        searchQuery: String? = null,
        selectedTestamentFilter: BookTestamentFilter? = null,
    ) {
        val currentState = uiState.value
        val currentQuery = searchQuery ?: (currentState as? BooksUiState.Success)?.searchQuery.orEmpty()
        val currentTestamentFilter = selectedTestamentFilter
            ?: persistedTestamentValue
            ?: (currentState as? BooksUiState.Success)?.selectedTestamentFilter
            ?: BookTestamentFilter.All
        val currentTestament = currentTestamentFilter.testament

        val isOnlyRead = activeFilterTypes.contains(BookFilterType.OnlyRead)
        val isOnlyUnread = activeFilterTypes.contains(BookFilterType.OnlyUnread)
        val isFavoritesOnly = activeFilterTypes.contains(BookFilterType.Favorites)

        val presentationModels = allBooks.map { book ->
            val totalChapters = book.chapters.size
            val readChapters = book.chapters.count { it.isRead }
            val progress = if (totalChapters > 0) readChapters.toFloat() / totalChapters else 0f
            val percentage = (progress * 100).toInt()
            val isCompleted = progress >= 1f

            val bookLocalizedName = bookNames[book.id] ?: book.id.name

            BookPresentationModel(
                id = book.id,
                name = bookLocalizedName,
                chapterProgressText = "$readChapters / $totalChapters",
                progress = progress,
                percentageText = "$percentage%",
                isCompleted = isCompleted,
                isFavorite = book.isFavorite,
            )
        }

        val isSearchFilterOrSortActive = currentQuery.isNotBlank() ||
            activeFilterTypes.isNotEmpty() ||
            sortOrder != null

        val filtered = presentationModels.filter { book ->
            val matchesQuery = if (currentQuery.isBlank()) {
                true
            } else {
                book.name.removeAccents().contains(
                    currentQuery.removeAccents(),
                    ignoreCase = true,
                )
            }
            val matchesOnlyRead = if (isOnlyRead) book.isCompleted else true
            val matchesOnlyUnread = if (isOnlyUnread) !book.isCompleted else true
            val matchesFavorites = if (isFavoritesOnly) book.isFavorite else true
            val matchesTestament = if (isSearchFilterOrSortActive || currentTestament == null) {
                true
            } else {
                bookGroupMapper.fromBookId(book.id).testament == currentTestament
            }

            matchesQuery && matchesOnlyRead && matchesOnlyUnread && matchesFavorites && matchesTestament
        }

        val filterOptions = listOf(
            BookFilterOption(
                type = BookFilterType.OnlyRead,
                isSelected = isOnlyRead,
            ),
            BookFilterOption(
                type = BookFilterType.OnlyUnread,
                isSelected = isOnlyUnread,
            ),
            BookFilterOption(
                type = BookFilterType.Favorites,
                isSelected = isFavoritesOnly,
            ),
        )

        val categorizedBooks = bookCategorizationMapper
            .map(filtered)
            .mapValues { (_, groups) ->
                groups.map { group ->
                    group.copy(
                        books = when (sortOrder) {
                            BookSortOrder.AlphabeticalAscending -> group.books.sortedBy { it.name.removeAccents() }

                            BookSortOrder.AlphabeticalDescending -> group.books.sortedByDescending {
                                it.name
                                    .removeAccents()
                            }

                            null -> group.books
                        },
                    )
                }
            }

        uiState.update {
            BooksUiState.Success(
                books = presentationModels,
                filteredBooks = when (sortOrder) {
                    BookSortOrder.AlphabeticalAscending -> filtered.sortedBy { it.name.removeAccents() }
                    BookSortOrder.AlphabeticalDescending -> filtered.sortedByDescending { it.name.removeAccents() }
                    null -> filtered
                },
                selectedTestamentFilter = currentTestamentFilter,
                searchQuery = currentQuery,
                filterOptions = filterOptions,
                shouldShowTestamentToggle = !isSearchFilterOrSortActive,
                isFilterMenuVisible = isFilterMenuVisible,
                isSortMenuVisible = isSortMenuVisible,
                isTestamentMenuVisible = isTestamentMenuVisible,
                sortOrder = sortOrder,
                visibleGroups = if (currentTestament == null) {
                    BookTestament.entries.flatMap { categorizedBooks[it].orEmpty() }
                } else {
                    categorizedBooks[currentTestament].orEmpty()
                },
                layoutFormat = layoutFormat,
            )
        }
    }

    private companion object {
        const val SOURCE_BOOKS_LIST = "books_list"
    }
}

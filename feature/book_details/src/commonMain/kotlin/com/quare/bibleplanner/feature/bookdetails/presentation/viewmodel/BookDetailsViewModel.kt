package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateBookReadStatusUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.loginnudge.domain.usecase.RequestLoginNudgeIfNeeded
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.core.review.domain.usecase.RequestReviewIfNeeded
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import com.quare.bibleplanner.ui.utils.observe
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BookDetailsViewModel internal constructor(
    private val booksRepository: BooksRepository,
    private val markBookRead: UpdateBookReadStatusUseCase,
    private val requestLoginNudgeIfNeeded: RequestLoginNudgeIfNeeded,
    private val navigator: Navigator,
    val platform: Platform,
    route: BookDetailsNavRoute,
    bookGroupMapper: BookGroupMapper,
    requestReviewIfNeeded: RequestReviewIfNeeded,
    trackEvent: TrackEvent,
    getBookByIdFlow: GetBookByIdFlowUseCase,
) : TrackedViewModel<BookDetailsUiEvent>(trackEvent) {
    private val bookId = BookId.valueOf(route.bookId)

    val uiState: StateFlow<BookDetailsUiState>
        field = MutableStateFlow<BookDetailsUiState>(BookDetailsUiState.Loading)

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<BookDetailsUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    private val successState get() = uiState.value as? BookDetailsUiState.Success

    private var previousAllChaptersRead: Boolean? = null

    init {
        observe(getBookByIdFlow(bookId)) { fetchedBook ->
            val book = fetchedBook ?: return@observe
            val totalChapters = book.chapters.size
            val readChapters = book.chapters.count { it.isRead }
            val progress = if (totalChapters > 0) readChapters.toFloat() / totalChapters else 0f
            val readPercentage = if (totalChapters > 0) readChapters * PERCENT / totalChapters else 0
            val areAllChaptersRead = totalChapters > 0 && readChapters == totalChapters
            val justCompletedBook = previousAllChaptersRead == false && areAllChaptersRead
            previousAllChaptersRead = areAllChaptersRead

            val bookGroup = bookGroupMapper.fromBookId(book.id)

            uiState.update { currentState ->
                val isSynopsisExpanded = (currentState as? BookDetailsUiState.Success)?.isSynopsisExpanded ?: false
                BookDetailsUiState.Success(
                    id = book.id,
                    chapters = book.chapters,
                    progress = progress,
                    readChaptersCount = readChapters,
                    totalChaptersCount = totalChapters,
                    readPercentage = readPercentage,
                    areAllChaptersRead = areAllChaptersRead,
                    isFavorite = book.isFavorite,
                    bookGroup = bookGroup,
                    isSynopsisExpanded = isSynopsisExpanded,
                )
            }

            if (justCompletedBook) {
                requestReviewIfNeeded(ReviewTrigger.BOOK_COMPLETED)
            }
        }
    }

    override fun handleEvent(event: BookDetailsUiEvent) {
        when (event) {
            BookDetailsUiEvent.OnBackClick -> navigator.navigateBack()

            BookDetailsUiEvent.OnToggleFavorite -> {
                successState?.let {
                    val isFavorite = !it.isFavorite
                    trackEvent(
                        name = AnalyticsEventNames.BOOK_FAVORITE_TOGGLED,
                        params = mapOf(
                            AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                            AnalyticsParams.IS_FAVORITE to isFavorite,
                            AnalyticsParams.SOURCE to SOURCE_BOOK_DETAILS,
                        ),
                    )
                    viewModelScope.launch {
                        booksRepository.updateBookFavoriteStatus(
                            bookId = bookId,
                            isFavorite = isFavorite,
                        )
                        requestLoginNudgeIfNeeded()
                    }
                }
            }

            BookDetailsUiEvent.OnToggleSynopsisExpanded -> {
                successState?.let {
                    val isExpanded = !it.isSynopsisExpanded
                    uiState.update { currentState ->
                        (currentState as? BookDetailsUiState.Success)?.copy(
                            isSynopsisExpanded = isExpanded,
                        ) ?: currentState
                    }
                    trackEvent(
                        name = AnalyticsEventNames.SYNOPSIS_TOGGLED,
                        params = mapOf(
                            AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                            AnalyticsParams.IS_EXPANDED to isExpanded,
                        ),
                    )
                }
            }

            BookDetailsUiEvent.OnToggleAllChapters -> {
                successState?.let {
                    val isRead = !it.areAllChaptersRead
                    trackEvent(
                        name = AnalyticsEventNames.BOOK_READ_TOGGLED,
                        params = mapOf(
                            AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                            AnalyticsParams.IS_READ to isRead,
                        ),
                    )
                    viewModelScope.launch {
                        markBookRead(
                            bookId = bookId,
                            isRead = isRead,
                        )
                        requestLoginNudgeIfNeeded()
                    }
                }
            }

            is BookDetailsUiEvent.OnChapterClick -> {
                successState?.let {
                    viewModelScope.launch {
                        navigator.navigate(
                            ReadNavRoute(
                                bookId = bookId.name,
                                chapterNumber = event.chapterNumber,
                                isChapterRead = it.chapters
                                    .find { chapterModel ->
                                        chapterModel.number == event.chapterNumber
                                    }?.isRead ?: return@launch,
                                isFromBookDetails = true,
                                targetVerseNumbers = emptyList(),
                            ),
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val SOURCE_BOOK_DETAILS = "book_details"
        const val PERCENT = 100
    }
}

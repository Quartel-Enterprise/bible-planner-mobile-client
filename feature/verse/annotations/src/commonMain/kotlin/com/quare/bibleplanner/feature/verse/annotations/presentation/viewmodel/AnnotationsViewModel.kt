package com.quare.bibleplanner.feature.verse.annotations.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.usecase.IsWholeChapterRead
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersion
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningType
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetMaxFreeVerseNotesAmount
import com.quare.bibleplanner.core.verseannotations.domain.usecase.RemovePassageAnnotations
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ShouldBlockAddVerseNote
import com.quare.bibleplanner.feature.verse.annotations.domain.usecase.ObserveAnnotationEntries
import com.quare.bibleplanner.feature.verse.annotations.domain.usecase.ObserveOtherVersionAnnotationCounts
import com.quare.bibleplanner.feature.verse.annotations.presentation.factory.AnnotationsContentFactory
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationDateRange
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationFilterMenu
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationItemUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPeriod
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationTypeFilter
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsContentUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsOverlayState
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiAction
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiEvent
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiState
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import software.quare.loadable.Loadable
import software.quare.loadable.toLoaded
import kotlin.time.Instant

class AnnotationsViewModel internal constructor(
    private val removePassageAnnotations: RemovePassageAnnotations,
    private val isWholeChapterRead: IsWholeChapterRead,
    private val setSelectedVersion: SetSelectedVersion,
    private val shouldBlockAddVerseNote: ShouldBlockAddVerseNote,
    private val getMaxFreeVerseNotesAmount: GetMaxFreeVerseNotesAmount,
    private val navigator: Navigator,
    val platform: Platform,
    contentFactory: AnnotationsContentFactory,
    observeAnnotationEntries: ObserveAnnotationEntries,
    observeOtherVersionAnnotationCounts: ObserveOtherVersionAnnotationCounts,
    trackEvent: TrackEvent,
) : TrackedViewModel<AnnotationsUiEvent>(trackEvent) {
    private val filters = MutableStateFlow(AnnotationsContentFactory.noFilters)
    private val overlay = MutableStateFlow(
        AnnotationsOverlayState(
            openMenuItemKey = null,
            openFilterMenu = null,
            pendingRemoval = null,
            isCustomRangePickerOpen = false,
            isSearchOpen = false,
        ),
    )

    private var pendingNavigation: Job? = null

    val uiAction: SharedFlow<AnnotationsUiAction>
        field = MutableSharedFlow<AnnotationsUiAction>()

    val uiState: StateFlow<AnnotationsUiState> = combine(
        combine(
            observeAnnotationEntries(),
            observeOtherVersionAnnotationCounts(),
            filters,
            contentFactory::create,
        ).map<AnnotationsContentUiModel, Loadable<AnnotationsContentUiModel>>(AnnotationsContentUiModel::toLoaded)
            .onStart { emit(Loadable.Loading) },
        overlay,
        filters,
    ) { content, overlayState, currentFilters ->
        AnnotationsUiState(
            content = content,
            openMenuItemKey = overlayState.openMenuItemKey,
            openFilterMenu = overlayState.openFilterMenu,
            pendingRemoval = overlayState.pendingRemoval,
            isCustomRangePickerOpen = overlayState.isCustomRangePickerOpen,
            isSearchOpen = overlayState.isSearchOpen,
            searchQuery = currentFilters.query,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AnnotationsUiState(
            content = Loadable.Loading,
            openMenuItemKey = null,
            openFilterMenu = null,
            pendingRemoval = null,
            isCustomRangePickerOpen = false,
            isSearchOpen = false,
            searchQuery = "",
        ),
    )

    val stateWatcher: FlowWatcher<AnnotationsUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<AnnotationsUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: AnnotationsUiEvent) {
        when (event) {
            AnnotationsUiEvent.OnBackClick -> navigator.navigateBack()

            AnnotationsUiEvent.OnSearchClick -> overlay.update {
                it.copy(
                    isSearchOpen = true,
                    openMenuItemKey = null,
                )
            }

            is AnnotationsUiEvent.OnSearchQueryChange -> filters.update { it.copy(query = event.query) }

            AnnotationsUiEvent.OnSearchClearClick -> filters.update { it.copy(query = "") }

            AnnotationsUiEvent.OnSearchCloseClick -> closeSearch()

            is AnnotationsUiEvent.OnTypeFilterClick -> toggleTypeFilter(event.type)

            is AnnotationsUiEvent.OnColorFilterClick -> toggleColorFilter(event.color)

            AnnotationsUiEvent.OnBookFilterClick -> openFilterMenu(AnnotationFilterMenu.BOOK)

            is AnnotationsUiEvent.OnBookSelected -> selectBook(event.bookId)

            AnnotationsUiEvent.OnPeriodFilterClick -> openFilterMenu(AnnotationFilterMenu.PERIOD)

            is AnnotationsUiEvent.OnPeriodSelected -> selectPeriod(event.period)

            is AnnotationsUiEvent.OnCustomRangeApply -> applyCustomRange(
                startUtcMillis = event.startUtcMillis,
                endUtcMillis = event.endUtcMillis,
            )

            AnnotationsUiEvent.OnCustomRangeDismiss -> overlay.update { it.copy(isCustomRangePickerOpen = false) }

            AnnotationsUiEvent.OnFilterMenuDismiss -> overlay.update { it.copy(openFilterMenu = null) }

            AnnotationsUiEvent.OnClearFiltersClick -> filters.update { AnnotationsContentFactory.noFilters }

            is AnnotationsUiEvent.OnItemClick -> openInChapter(event.item)

            is AnnotationsUiEvent.OnItemMenuClick -> overlay.update { it.copy(openMenuItemKey = event.item.key) }

            AnnotationsUiEvent.OnItemMenuDismiss -> closeItemMenu()

            is AnnotationsUiEvent.OnOpenInChapterClick -> openInChapter(event.item)

            is AnnotationsUiEvent.OnNoteClick -> openNote(event.item)

            is AnnotationsUiEvent.OnShareClick -> share(event.item)

            is AnnotationsUiEvent.OnRemoveClick -> overlay.update {
                it.copy(
                    openMenuItemKey = null,
                    pendingRemoval = event.item,
                )
            }

            is AnnotationsUiEvent.OnRemoveConfirm -> remove(event.item)

            AnnotationsUiEvent.OnRemoveCancel -> overlay.update { it.copy(pendingRemoval = null) }

            is AnnotationsUiEvent.OnUseVersionClick -> viewModelScope.launch {
                setSelectedVersion(event.bibleVersionId)
            }
        }
    }

    private fun toggleColorFilter(color: HighlightColor) {
        val isSelected = filters.value.color?.key != color.key
        filters.update { it.copy(color = color.takeIf { isSelected }) }
        trackEvent(
            name = AnalyticsEventNames.ANNOTATIONS_COLOR_FILTER_TOGGLED,
            params = mapOf(
                AnalyticsParams.COLOR to color.key,
                AnalyticsParams.IS_SELECTED to isSelected,
            ),
        )
    }

    private fun openFilterMenu(menu: AnnotationFilterMenu) {
        overlay.update { it.copy(openFilterMenu = menu) }
    }

    private fun closeSearch() {
        overlay.update { it.copy(isSearchOpen = false) }
        filters.update { it.copy(query = "") }
    }

    private fun toggleTypeFilter(type: AnnotationTypeFilter) {
        val newType = if (filters.value.type == type) AnnotationTypeFilter.ALL else type
        filters.update { it.copy(type = newType) }
        trackEvent(
            name = AnalyticsEventNames.ANNOTATIONS_TYPE_FILTER_CHANGED,
            params = mapOf(AnalyticsParams.FILTER_TYPE to newType.analyticsValue),
        )
    }

    private fun selectBook(bookId: BookId?) {
        val newBookId = bookId.takeUnless { it == filters.value.bookId }
        filters.update { it.copy(bookId = newBookId) }
        overlay.update { it.copy(openFilterMenu = null) }
        trackEvent(
            name = AnalyticsEventNames.ANNOTATIONS_BOOK_FILTER_CHANGED,
            params = mapOf(AnalyticsParams.BOOK_ID to (newBookId?.name?.lowercase() ?: ALL_BOOKS)),
        )
    }

    private fun selectPeriod(period: AnnotationPeriod) {
        val currentPeriod = filters.value.period
        if (period == AnnotationPeriod.CUSTOM && currentPeriod != AnnotationPeriod.CUSTOM) {
            overlay.update {
                it.copy(
                    openFilterMenu = null,
                    isCustomRangePickerOpen = true,
                )
            }
            trackEvent(
                name = AnalyticsEventNames.ANNOTATIONS_CUSTOM_RANGE_OPENED,
                params = emptyMap(),
            )
            return
        }
        val newPeriod = if (currentPeriod == period) AnnotationPeriod.ANY else period
        filters.update {
            it.copy(
                period = newPeriod,
                customRange = null,
            )
        }
        overlay.update { it.copy(openFilterMenu = null) }
        trackPeriodChanged(newPeriod)
    }

    private fun applyCustomRange(
        startUtcMillis: Long,
        endUtcMillis: Long?,
    ) {
        // Why: a second tap on Apply, or one that lands after the picker closed, would apply and track again.
        if (!overlay.value.isCustomRangePickerOpen) return
        val start = startUtcMillis.toUtcDate()
        val end = endUtcMillis?.toUtcDate() ?: start
        filters.update {
            it.copy(
                period = AnnotationPeriod.CUSTOM,
                customRange = AnnotationDateRange(
                    start = minOf(start, end),
                    end = maxOf(start, end),
                ),
            )
        }
        overlay.update { it.copy(isCustomRangePickerOpen = false) }
        trackPeriodChanged(AnnotationPeriod.CUSTOM)
    }

    private fun trackPeriodChanged(period: AnnotationPeriod) {
        trackEvent(
            name = AnalyticsEventNames.ANNOTATIONS_PERIOD_FILTER_CHANGED,
            params = mapOf(AnalyticsParams.PERIOD to period.analyticsValue),
        )
    }

    private fun Long.toUtcDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date

    private fun closeItemMenu() {
        overlay.update { it.copy(openMenuItemKey = null) }
    }

    private fun openInChapter(item: AnnotationItemUiModel) {
        closeItemMenu()
        val chapter = item.passage.chapter
        launchNavigation {
            navigator.navigate(
                ReadNavRoute(
                    bookId = chapter.bookId.name,
                    chapterNumber = chapter.chapterNumber,
                    isChapterRead = isWholeChapterRead(
                        chapterNumber = chapter.chapterNumber,
                        bookId = chapter.bookId,
                    ),
                    isFromBookDetails = false,
                    targetVerseNumbers = item.passage.verseNumbers,
                ),
            )
        }
    }

    private fun openNote(item: AnnotationItemUiModel) {
        closeItemMenu()
        val passage = item.passage
        launchNavigation {
            if (passage.note == null && shouldBlockAddVerseNote()) {
                blockAddVerseNote()
            } else {
                navigator.navigate(
                    VerseNoteNavRoute(
                        bibleVersionId = passage.chapter.bibleVersionId,
                        bookId = passage.chapter.bookId.name,
                        chapterNumber = passage.chapter.chapterNumber,
                        verseNumbers = passage.note?.verseNumbers ?: passage.verseNumbers,
                        noteId = passage.note?.id,
                    ),
                )
            }
        }
    }

    /*
     * Why: a double tap on a row or a menu option would push the chapter or the note twice, since each tap waits on a
     * suspending check first; taps while one is still on its way are ignored.
     */
    private fun launchNavigation(navigate: suspend () -> Unit) {
        if (pendingNavigation?.isActive == true) return
        pendingNavigation = viewModelScope.launch { navigate() }
    }

    private suspend fun blockAddVerseNote() {
        val maxFreeVerseNotes = getMaxFreeVerseNotesAmount()
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTES_LIMIT_REACHED,
            params = mapOf(
                AnalyticsParams.MAX_FREE_NOTES to maxFreeVerseNotes,
                AnalyticsParams.SOURCE to VERSE_NOTES_LIMIT_SOURCE,
            ),
        )
        navigator.navigate(
            AddNotesFreeWarningNavRoute(
                maxFreeNotesAmount = maxFreeVerseNotes,
                type = AddNotesFreeWarningType.VERSE,
            ),
        )
    }

    private fun share(item: AnnotationItemUiModel) {
        closeItemMenu()
        val passage = item.passage
        navigator.navigate(
            ShareVerseNavRoute(
                bookId = passage.chapter.bookId.name,
                chapterNumber = passage.chapter.chapterNumber,
                verseNumbers = passage.verseNumbers,
            ),
        )
    }

    private fun remove(item: AnnotationItemUiModel) {
        overlay.update { it.copy(pendingRemoval = null) }
        viewModelScope.launch {
            removePassageAnnotations(item.passage)
            uiAction.emit(AnnotationsUiAction.NotifyAnnotationRemoved)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val ALL_BOOKS = "all"
        const val VERSE_NOTES_LIMIT_SOURCE = "annotations"
    }
}

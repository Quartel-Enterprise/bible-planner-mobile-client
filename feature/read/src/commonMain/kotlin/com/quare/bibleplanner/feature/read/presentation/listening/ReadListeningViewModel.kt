package com.quare.bibleplanner.feature.read.presentation.listening

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.IsWholeChapterRead
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterChangeCause
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ReaderSidePanelRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetTodayListeningDay
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveIsChapterListeningEnabled
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveReaderSettings
import com.quare.bibleplanner.feature.read.presentation.listening.mapper.ListeningPlayerUiModelMapper
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningFinishOfferUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningSurface
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiAction
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.ui.utils.observe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ReadListeningViewModel internal constructor(
    private val route: ReadNavRoute,
    private val controller: ChapterListeningController,
    private val gate: ChapterListeningGate,
    private val playbackActions: ListeningPlaybackActions,
    private val followRequests: ListeningFollowRequests,
    private val navigator: Navigator,
    private val isWholeChapterRead: IsWholeChapterRead,
    private val booksRepository: BooksRepository,
    private val sidePanelRepository: ReaderSidePanelRepository,
    playerUiModelMapper: ListeningPlayerUiModelMapper,
    observeIsChapterListeningEnabled: ObserveIsChapterListeningEnabled,
    observeReaderSettings: ObserveReaderSettings,
    getTodayListeningDay: GetTodayListeningDay,
    trackEvent: TrackEvent,
) : TrackedViewModel<ReadListeningUiEvent>(trackEvent) {
    private val routeChapter = ChapterLocationModel(
        bookId = BookId.valueOf(route.bookId),
        chapterNumber = route.chapterNumber,
    )
    private val todayDay = MutableStateFlow<ListeningDayModel?>(null)
    private val isVerticalReading: StateFlow<Boolean> = observeReaderSettings()
        .map { settings -> settings.isVerticalReadingEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )
    private var isFollowingSession = followRequests.consume(routeChapter)
    private var isSidePanelAvailable = false

    /*
     * Why: null until the remembered choice is read, so the screen doesn't draw the study before the player it was
     * left on; a choice made here shows at once and is saved behind it.
     */
    private val sidePanel = MutableStateFlow<ReaderSidePanel?>(null)

    // Why: while a choice made here is being saved, an older value landing would turn the panel back for a moment.
    private var savingSidePanels = 0

    val uiAction: SharedFlow<ReadListeningUiAction>
        field = MutableSharedFlow<ReadListeningUiAction>(extraBufferCapacity = 1)

    val uiState: StateFlow<ReadListeningUiState> = combine(
        observeIsChapterListeningEnabled(),
        todayDay,
        controller.state,
        observeFinishOffer(),
        sidePanel,
    ) { isEnabled, day, state, finishOffer, sidePanel ->
        ReadListeningUiState(
            isAvailable = isEnabled,
            speed = state.settings.speed,
            todayChapters = day?.segments?.map { segment -> segment.chapter }.orEmpty(),
            player = state.session?.let { session ->
                playerUiModelMapper.map(
                    session = session,
                    speed = state.settings.speed,
                )
            },
            finishOffer = finishOffer,
            sidePanel = sidePanel,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ReadListeningUiState(
            isAvailable = false,
            speed = ChapterListeningSettingsModel.DEFAULT_SPEED,
            todayChapters = emptyList(),
            player = null,
            finishOffer = null,
            sidePanel = null,
        ),
    )

    // Why: SwiftUI can't collect a Flow; it observes listening through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ReadListeningUiState> by lazy {
        FlowWatcher(
            flow = uiState,
            scope = viewModelScope,
        )
    }

    val actionWatcher: FlowWatcher<ReadListeningUiAction> by lazy {
        FlowWatcher(
            flow = uiAction,
            scope = viewModelScope,
        )
    }

    init {
        controller.attachReader()
        if (!isFollowingSession) controller.followReader(routeChapter)
        viewModelScope.launch {
            todayDay.update { suspendRunCatching { getTodayListeningDay(routeChapter) }.getOrNull() }
        }
        followPlayerChapter()
        observe(sidePanelRepository.observe()) { panel ->
            if (savingSidePanels == 0) sidePanel.update { panel }
        }
        observe(controller.events) { event ->
            when (event) {
                ChapterListeningEventModel.SleepTimerEnded -> uiAction.emit(ReadListeningUiAction.ShowSleepTimerEnded)
            }
        }
    }

    override fun onCleared() {
        controller.detachReader()
        super.onCleared()
    }

    override fun handleEvent(event: ReadListeningUiEvent) {
        when (event) {
            is ReadListeningUiEvent.OnListenClick -> listen(event)

            ReadListeningUiEvent.OnMiniPlayerClick -> openPlayer()

            ReadListeningUiEvent.OnPlayPauseClick -> playbackActions.togglePlayPause(ListeningSurface.MINI_PLAYER)

            ReadListeningUiEvent.OnNextVerseClick -> controller.nextVerse()

            ReadListeningUiEvent.OnCloseClick -> controller.stop()

            ReadListeningUiEvent.OnUnavailableActionClick -> playbackActions.handleUnavailableAction(
                scope = viewModelScope,
                surface = ListeningSurface.MINI_PLAYER,
            )

            ReadListeningUiEvent.OnUnlockNextClick -> playbackActions.unlockLockedChapter(
                scope = viewModelScope,
                surface = ListeningSurface.MINI_PLAYER,
            )

            ReadListeningUiEvent.OnFinishOfferDismissClick -> controller.dismissFinishOffer()

            ReadListeningUiEvent.OnBackToVerseClick -> Unit

            is ReadListeningUiEvent.OnSidePanelSelect -> showSidePanel(event.panel)

            is ReadListeningUiEvent.OnSidePanelAvailabilityChange -> isSidePanelAvailable = event.isAvailable
        }
    }

    private fun listen(event: ReadListeningUiEvent.OnListenClick) {
        val session = controller.state.value.session
        val isActive = session?.segment?.chapter == event.chapter
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_ENTRY_CLICKED,
            params = mapOf(
                AnalyticsParams.SOURCE to event.source.key,
                AnalyticsParams.IS_ACTIVE to isActive,
            ),
        )
        if (isActive) {
            openPlayer()
            return
        }
        gate.request(
            scope = viewModelScope,
            chapter = event.chapter,
            onAllowed = {
                start(event.chapter)
                // Why: beside the reader the full player has room at once; on a phone it stays a tap away.
                if (isSidePanelAvailable) showSidePanel(ReaderSidePanel.LISTEN)
            },
        )
    }

    // Why: with a panel beside the reader the player is that panel, so nothing is opened over the text.
    private fun openPlayer() {
        if (isSidePanelAvailable) {
            showSidePanel(ReaderSidePanel.LISTEN)
        } else {
            navigator.navigate(ChapterListeningPlayerNavRoute)
        }
    }

    private fun showSidePanel(panel: ReaderSidePanel) {
        sidePanel.update { panel }
        savingSidePanels++
        viewModelScope.launch {
            // Why: a choice that could not be saved still holds for this reader, it only isn't remembered.
            suspendRunCatching { sidePanelRepository.set(panel) }
            savingSidePanels--
        }
    }

    private fun start(chapter: ChapterLocationModel) {
        val day = todayDay.value?.takeIf { day -> day.segments.any { segment -> segment.chapter == chapter } }
        if (day == null) {
            controller.startChapter(
                chapter = chapter,
                shouldForceCanonOrder = route.isFromBookDetails,
            )
        } else {
            controller.startDayReading(
                day = day,
                chapter = chapter,
            )
        }
    }

    /*
     * Why: only a reader that was showing the session's chapter follows it, and only when the player
     * moved on by itself; a reader the person opened elsewhere keeps its chapter.
     */
    private fun followPlayerChapter() {
        observe(
            controller.state
                .mapNotNull { state -> state.session }
                .map { session -> session.segment.chapter to session.chapterChangeCause }
                .distinctUntilChanged(),
        ) { (chapter, cause) ->
            if (chapter == routeChapter) {
                isFollowingSession = true
                return@observe
            }
            val shouldFollow = isFollowingSession && cause == ChapterChangeCause.PLAYER && !isVerticalReading.value
            isFollowingSession = false
            if (shouldFollow) openChapter(chapter)
        }
    }

    private suspend fun openChapter(chapter: ChapterLocationModel) {
        followRequests.request(chapter)
        navigator.navigateReplacing(
            current = route,
            route = ReadNavRoute(
                bookId = chapter.bookId.name,
                chapterNumber = chapter.chapterNumber,
                isChapterRead = isWholeChapterRead(
                    chapterNumber = chapter.chapterNumber,
                    bookId = chapter.bookId,
                ),
                isFromBookDetails = route.isFromBookDetails,
                targetVerseNumbers = emptyList(),
            ),
        )
    }

    private fun observeFinishOffer(): Flow<ListeningFinishOfferUiModel?> = controller.state
        .map { state -> state.session?.let(::toFinishOffer) }
        .distinctUntilChanged()
        .flatMapLatest { offer ->
            if (offer == null) {
                flowOf(null)
            } else {
                observeIsChapterRead(offer.chapter).map { isRead -> offer.takeIf { !isRead } }
            }
        }

    private fun toFinishOffer(session: ListeningSessionModel): ListeningFinishOfferUiModel? {
        val finishedChapter = session.finishedChapter ?: return null
        return ListeningFinishOfferUiModel(
            chapter = finishedChapter,
            playingChapter = session.segment.chapter.takeIf { chapter -> chapter != finishedChapter },
        )
    }

    private fun observeIsChapterRead(chapter: ChapterLocationModel): Flow<Boolean> = booksRepository
        .getBookByIdFlow(chapter.bookId)
        .map { book -> book?.chapters?.find { it.number == chapter.chapterNumber }?.isRead == true }
        .distinctUntilChanged()
}

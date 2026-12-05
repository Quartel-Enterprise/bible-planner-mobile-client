package com.quare.bibleplanner.feature.read.presentation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.books.domain.usecase.IsWholeChapterRead
import com.quare.bibleplanner.core.books.domain.usecase.ToggleWholeChapterReadStatus
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyAccessModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyQuotaModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.PendingVerseFocusModel
import com.quare.bibleplanner.core.chapterstudy.domain.store.PendingVerseFocusStore
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.GetChapterStudyAccess
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.PrefetchChapterStudyStatus
import com.quare.bibleplanner.core.chapterstudy.testing.FakeChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockSurface
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.plan.domain.usecase.GetCompletedDayForChapter
import com.quare.bibleplanner.core.plan.domain.usecase.ObserveDayCompletionCandidates
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.studyunlock.domain.store.StudyUnlockResultStore
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionsModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderFocusAid
import com.quare.bibleplanner.feature.read.domain.model.ReaderFontSize
import com.quare.bibleplanner.feature.read.domain.model.ReaderRulerLines
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.domain.usecase.GetNextChapter
import com.quare.bibleplanner.feature.read.domain.usecase.GetPreviousChapter
import com.quare.bibleplanner.feature.read.domain.usecase.ReadChapterUseCases
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import com.quare.bibleplanner.feature.read.fake.FakeObserveReadData
import com.quare.bibleplanner.feature.read.fake.FakeVerseSelectionStore
import com.quare.bibleplanner.feature.read.fake.RecordingBibleVersionDownloaderFacade
import com.quare.bibleplanner.feature.read.fake.ThrowingBibleVersionDownloaderFacade
import com.quare.bibleplanner.feature.read.presentation.daycompletion.ReadDayCompletionFactory
import com.quare.bibleplanner.feature.read.presentation.mapper.ReadUiStateMapper
import com.quare.bibleplanner.feature.read.presentation.model.ChapterStudyEntrySource
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadDataUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadHeaderUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReaderMoreOption
import com.quare.bibleplanner.feature.read.presentation.model.VerseFocusUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseNoteMarkPosition
import com.quare.bibleplanner.feature.read.presentation.model.VerseNoteMarkUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import com.quare.bibleplanner.feature.read.presentation.moreoptions.ReadMoreOptionsHandler
import com.quare.bibleplanner.feature.read.presentation.study.ReadChapterStudyBadgeLoader
import com.quare.bibleplanner.feature.read.presentation.study.ReadChapterStudyOpener
import com.quare.bibleplanner.feature.read.presentation.vertical.ReadVerticalChaptersFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import software.quare.loadable.Loadable
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class ReadViewModelTest {
    private val chapterStudyCoordinator = FakeChapterStudyGenerationCoordinator()
    private val studyUnlockResultStore = StudyUnlockResultStore()
    private var isRewardedUnlockOffered = false
    private var chapterStudyQuota: ChapterStudyQuotaModel? = null
    private val chapterStudyBadges = MutableStateFlow<Map<ChapterStudyTargetModel, ChapterStudyBadgeModel>>(emptyMap())
    private val dayReadingCompleteCommand: NavigationCommand = NavigationCommand.Navigate(
        DayReadingCompleteNavRoute(
            dayNumber = 2,
            weekNumber = 1,
            readingPlanType = "CHRONOLOGICAL",
        ),
    )

    private val completedDay = PlanDayLocationModel(
        weekNumber = 1,
        dayNumber = 2,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )

    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var viewModel: ReadViewModel
    private val navigator = Navigator()
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var commands: List<NavigationCommand>
    private lateinit var selectionsAtCommands: List<VerseSelection?>
    private lateinit var selectionStore: FakeVerseSelectionStore
    private lateinit var trackedEvents: MutableList<String>
    private lateinit var prefetchedDays: MutableList<PlanDayLocationModel>
    private lateinit var focusAidWrites: MutableList<ReaderFocusAid>
    private lateinit var verticalReadingWrites: MutableList<Boolean>
    private lateinit var trackedEventParams: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var pendingVerseFocusStore: PendingVerseFocusStore
    private lateinit var chapterStudyAccessTargets: MutableList<ChapterStudyTargetModel>
    private lateinit var prefetchedChapterStudyTargets: MutableList<ChapterStudyTargetModel>

    private val chapterStudyClick = ReadUiEvent.OnChapterStudyClick(
        bookId = BookId.GEN,
        chapterNumber = 3,
        source = ChapterStudyEntrySource.TOP_BAR,
    )
    private val chapterStudyCommand: NavigationCommand = NavigationCommand.Navigate(
        ChapterStudyNavRoute(
            bookId = "GEN",
            chapterNumber = 3,
            isCompanion = false,
        ),
    )
    private var notificationPermissionRequests = 0
    private val nextGenesisChapter = GetNextChapter { _, chapterNumber, _ ->
        ReadNavigationSuggestionModel(
            bookId = BookId.GEN,
            chapterNumber = chapterNumber + 1,
        )
    }
    private val previousGenesisChapter = GetPreviousChapter { _, chapterNumber, _ ->
        ReadNavigationSuggestionModel(
            bookId = BookId.GEN,
            chapterNumber = chapterNumber - 1,
        )
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN target verses in the route WHEN opening THEN asks the screen to focus them until shown`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(targetVerseNumbers = listOf(4, 5))
            val focus = viewModel.uiState.value.verseFocus

            // When
            viewModel.onEvent(ReadUiEvent.OnVerseFocusShown)
            runCurrent()

            // Then
            assertEquals(
                expected = VerseFocusUiModel(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                    verseNumbers = listOf(4, 5),
                ),
                actual = focus,
            )
            assertNull(viewModel.uiState.value.verseFocus)
        }

    @Test
    fun `GIVEN target verses WHEN a native UI watches the state THEN receives the focus and its clearing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(targetVerseNumbers = listOf(4, 5))
            val states = mutableListOf<ReadUiState>()
            viewModel.stateWatcher.observe { states += it }

            // When
            viewModel.onEvent(ReadUiEvent.OnVerseFocusShown)
            runCurrent()

            // Then
            assertEquals(listOf(4, 5), states.first().verseFocus?.verseNumbers)
            assertNull(states.last().verseFocus)
        }

    @Test
    fun `GIVEN no target verses WHEN opening THEN focuses nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val focus = viewModel.uiState.value.verseFocus

        // Then
        assertNull(focus)
    }

    @Test
    fun `GIVEN a chapter WHEN tapping a verse THEN marks it as selected in the chapter`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(verseClick(2))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(2),
            actual = selectedVerseNumbers(),
        )
        assertTrue(trackedEvents.contains("verse_selection_toggled"))
    }

    @Test
    fun `GIVEN no selection WHEN picking the first verse THEN opens the selection panel`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(verseClick(2))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Navigate(VerseSelectionNavRoute)),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN tapping another verse THEN does not reopen the panel`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(verseClick(1))

        // When
        viewModel.onEvent(verseClick(2))
        runCurrent()

        // Then
        assertEquals(
            expected = 1,
            actual = commands.size,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN tapping it again THEN drops it from the selection`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(verseClick(1))

        // When
        viewModel.onEvent(verseClick(1))
        runCurrent()

        // Then
        assertNull(selectionStore.selection.value)
        assertTrue(selectedVerseNumbers().isEmpty())
    }

    @Test
    fun `GIVEN a single selected verse WHEN tapping it again THEN closes the panel`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(verseClick(1))

        // When
        viewModel.onEvent(verseClick(1))
        runCurrent()

        // Then
        assertEquals(
            expected = NavigationCommand.NavigateBack,
            actual = commands.last(),
        )
    }

    @Test
    fun `GIVEN an open chapter WHEN tapping appearance THEN opens the appearance sheet`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReadUiEvent.OnAppearanceClick)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Navigate(ReaderAppearanceNavRoute)),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN a note mark WHEN tapping its icon THEN opens the note editor over every verse of the note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                ReadUiEvent.OnNoteIconClick(
                    chapter = testChapter,
                    noteMark = VerseNoteMarkUiModel(
                        noteId = "note-1",
                        noteVerseNumbers = listOf(2, 3, 5),
                        position = VerseNoteMarkPosition.MIDDLE,
                    ),
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        VerseNoteNavRoute(
                            bibleVersionId = testChapter.bibleVersionId,
                            bookId = testChapter.bookId.name,
                            chapterNumber = testChapter.chapterNumber,
                            verseNumbers = listOf(2, 3, 5),
                            noteId = "note-1",
                        ),
                    ),
                ),
                actual = commands,
            )
            assertTrue(trackedEventParams.contains("verse_note_icon_clicked" to mapOf<String, Any>("verse_count" to 3)))
        }

    @Test
    fun `GIVEN the last unread chapter of the day WHEN marking it read THEN opens the day-complete sheet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                toggleWholeChapterReadStatus = { _, _ -> true },
                getCompletedDayForChapter = { _, _ -> completedDay },
            )

            // When
            viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.GEN, 3))
            runCurrent()

            // Then
            assertEquals(
                expected = dayReadingCompleteCommand,
                actual = commands.last(),
            )
        }

    @Test
    fun `GIVEN a chapter heard to the end WHEN marking it read from the offer THEN tracks the listening source`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                toggleWholeChapterReadStatus = { _, _ -> true },
                getCompletedDayForChapter = { _, _ -> null },
                isWholeChapterRead = { _, _ -> false },
            )

            // When
            viewModel.onEvent(
                ReadUiEvent.OnListeningMarkReadClick(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                ),
            )
            runCurrent()

            // Then
            assertTrue(viewModel.uiState.value.header.isChapterRead)
            assertTrue(
                trackedEventParams.contains(
                    "chapter_read_toggled" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "chapter_number" to 3,
                        "is_read" to true,
                        "source" to "listening_offer",
                    ),
                ),
            )
        }

    @Test
    fun `GIVEN a chapter already read WHEN marking it from the offer THEN keeps it read`() = runTest(testDispatcher) {
        // Given
        var toggleCount = 0
        prepareScenario(
            toggleWholeChapterReadStatus = { _, _ ->
                toggleCount++
                false
            },
            isWholeChapterRead = { _, _ -> true },
        )

        // When
        viewModel.onEvent(
            ReadUiEvent.OnListeningMarkReadClick(
                bookId = BookId.GEN,
                chapterNumber = 3,
            ),
        )
        runCurrent()

        // Then
        assertEquals(0, toggleCount)
    }

    @Test
    fun `GIVEN the suggestion in banner mode WHEN finishing the day THEN shows the banner instead of the sheet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                toggleWholeChapterReadStatus = { _, _ -> true },
                getCompletedDayForChapter = { _, _ -> completedDay },
                studySuggestionSettings = StudySuggestionSettingsModel(
                    isEnabled = true,
                    mode = StudySuggestionMode.BANNER,
                ),
            )

            // When
            viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.GEN, 3))
            runCurrent()

            // Then
            assertTrue(commands.none { it == dayReadingCompleteCommand })
            assertEquals(
                expected = completedDay,
                actual = viewModel.uiState.value.dayCompletionBanner,
            )
        }

    @Test
    fun `GIVEN a shown day completion banner WHEN dismissing it THEN clears it from the state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                toggleWholeChapterReadStatus = { _, _ -> true },
                getCompletedDayForChapter = { _, _ -> completedDay },
                studySuggestionSettings = StudySuggestionSettingsModel(
                    isEnabled = true,
                    mode = StudySuggestionMode.BANNER,
                ),
            )
            viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.GEN, 3))
            runCurrent()

            // When
            viewModel.onEvent(ReadUiEvent.OnDayCompletionBannerDismissed)
            runCurrent()

            // Then
            assertNull(viewModel.uiState.value.dayCompletionBanner)
        }

    @Test
    fun `GIVEN the suggestion disabled WHEN finishing the day THEN keeps quiet about the finished day`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                toggleWholeChapterReadStatus = { _, _ -> true },
                getCompletedDayForChapter = { _, _ -> completedDay },
                studySuggestionSettings = StudySuggestionSettingsModel(
                    isEnabled = false,
                    mode = StudySuggestionMode.DIALOG,
                ),
            )

            // When
            viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.GEN, 3))
            runCurrent()

            // Then
            assertTrue(commands.none { it == dayReadingCompleteCommand })
            assertNull(viewModel.uiState.value.dayCompletionBanner)
        }

    @Test
    fun `GIVEN a known candidate chapter WHEN marking it read THEN opens the day-complete sheet on the tap itself`() =
        runTest(testDispatcher) {
            // Given
            val writeGate = CompletableDeferred<Unit>()
            prepareScenario(
                toggleWholeChapterReadStatus = { _, _ ->
                    writeGate.await()
                    true
                },
                getCompletedDayForChapter = { _, _ -> error("unused") },
                dayCompletionCandidates = mapOf(
                    ChapterLocationModel(
                        bookId = BookId.GEN,
                        chapterNumber = 3,
                    ) to completedDay,
                ),
            )

            // When
            viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.GEN, 3))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(dayReadingCompleteCommand),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN the sheet opened on the tap WHEN the read write completes THEN does not open it again`() =
        runTest(testDispatcher) {
            // Given
            val writeGate = CompletableDeferred<Unit>()
            prepareScenario(
                toggleWholeChapterReadStatus = { _, _ ->
                    writeGate.await()
                    true
                },
                getCompletedDayForChapter = { _, _ -> error("unused") },
                dayCompletionCandidates = mapOf(
                    ChapterLocationModel(
                        bookId = BookId.GEN,
                        chapterNumber = 3,
                    ) to completedDay,
                ),
            )
            viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.GEN, 3))
            runCurrent()

            // When
            writeGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(dayReadingCompleteCommand),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN a day the reader is about to finish WHEN opening THEN prefetches its study quota`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                dayCompletionCandidates = mapOf(
                    ChapterLocationModel(
                        bookId = BookId.GEN,
                        chapterNumber = 3,
                    ) to completedDay,
                ),
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(completedDay),
                actual = prefetchedDays,
            )
        }

    @Test
    fun `GIVEN a chapter WHEN marking it read THEN looks the day up by that chapter`() = runTest(testDispatcher) {
        // Given
        var lookedUpChapter: Pair<BookId, Int>? = null
        prepareScenario(
            toggleWholeChapterReadStatus = { _, _ -> true },
            getCompletedDayForChapter = { bookId, chapterNumber ->
                lookedUpChapter = bookId to chapterNumber
                null
            },
        )

        // When
        viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.EXO, 7))
        runCurrent()

        // Then
        assertEquals(
            expected = BookId.EXO to 7,
            actual = lookedUpChapter,
        )
    }

    @Test
    fun `GIVEN a day with unread chapters left WHEN marking a chapter read THEN does not open the sheet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                toggleWholeChapterReadStatus = { _, _ -> true },
                getCompletedDayForChapter = { _, _ -> null },
            )

            // When
            viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.GEN, 3))
            runCurrent()

            // Then
            assertTrue(commands.none { it is NavigationCommand.Navigate && it.route is DayReadingCompleteNavRoute })
        }

    @Test
    fun `GIVEN a read chapter WHEN unmarking it THEN does not open the sheet`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            toggleWholeChapterReadStatus = { _, _ -> false },
            getCompletedDayForChapter = { _, _ -> error("unused") },
        )

        // When
        viewModel.onEvent(ReadUiEvent.ToggleReadStatus(BookId.GEN, 3))
        runCurrent()

        // Then
        assertTrue(commands.isEmpty())
    }

    private fun selectedVerseNumbers(): List<Int> = (viewModel.uiState.value.content as ReadContentUiState.Success)
        .chapters
        .single()
        .verses
        .filter { it.isSelected }
        .map { it.number }

    private fun verseClick(verseNumber: Int): ReadUiEvent.OnVerseClick = ReadUiEvent.OnVerseClick(
        chapter = testChapter,
        verseNumber = verseNumber,
    )

    @Test
    fun `GIVEN vertical reading on WHEN reaching the end THEN shows the next chapter placeholder`() =
        runTest(testDispatcher) {
            // Given
            val nextChapter = CompletableDeferred<ReadNavigationSuggestionModel?>()
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = { _, _, _ -> nextChapter.await() },
            )

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // Then
            assertTrue(viewModel.uiState.value.isLoadingNextChapter)
        }

    @Test
    fun `GIVEN a next chapter lookup in progress WHEN the next chapter is appended THEN drops the placeholder`() =
        runTest(testDispatcher) {
            // Given
            val nextChapter = CompletableDeferred<ReadNavigationSuggestionModel?>()
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = { _, _, _ -> nextChapter.await() },
            )
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // When
            nextChapter.complete(
                ReadNavigationSuggestionModel(
                    bookId = BookId.GEN,
                    chapterNumber = 4,
                ),
            )
            runCurrent()

            // Then
            assertFalse(viewModel.uiState.value.isLoadingNextChapter)
        }

    @Test
    fun `GIVEN vertical reading off WHEN reaching the end THEN keeps the placeholder away`() = runTest(testDispatcher) {
        // Given
        prepareScenario(getNextChapter = { _, _, _ -> error("unused") })

        // When
        viewModel.onEvent(ReadUiEvent.OnReachedEnd)
        runCurrent()

        // Then
        assertFalse(viewModel.uiState.value.isLoadingNextChapter)
    }

    @Test
    fun `GIVEN the end of the reading order WHEN reaching the end THEN keeps the placeholder away`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isVerticalReadingEnabled = true)

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // Then
            assertFalse(viewModel.uiState.value.isLoadingNextChapter)
        }

    @Test
    fun `GIVEN vertical reading on WHEN reaching the start THEN shows the previous chapter placeholder`() =
        runTest(testDispatcher) {
            // Given
            val previousChapter = CompletableDeferred<ReadNavigationSuggestionModel?>()
            prepareScenario(
                isVerticalReadingEnabled = true,
                getPreviousChapter = { _, _, _ -> previousChapter.await() },
            )

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedStart)
            runCurrent()

            // Then
            assertTrue(viewModel.uiState.value.isLoadingPreviousChapter)
        }

    @Test
    fun `GIVEN a previous chapter lookup in progress WHEN it is prepended THEN drops the placeholder`() =
        runTest(testDispatcher) {
            // Given
            val previousChapter = CompletableDeferred<ReadNavigationSuggestionModel?>()
            prepareScenario(
                isVerticalReadingEnabled = true,
                getPreviousChapter = { _, _, _ -> previousChapter.await() },
            )
            viewModel.onEvent(ReadUiEvent.OnReachedStart)
            runCurrent()

            // When
            previousChapter.complete(
                ReadNavigationSuggestionModel(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                ),
            )
            runCurrent()

            // Then
            assertFalse(viewModel.uiState.value.isLoadingPreviousChapter)
        }

    @Test
    fun `GIVEN prepended chapters WHEN reaching the start THEN asks for the chapter before the earliest one`() =
        runTest(testDispatcher) {
            // Given
            val requestedChapters = mutableListOf<Int>()
            prepareScenario(
                isVerticalReadingEnabled = true,
                getPreviousChapter = { _, chapterNumber, _ ->
                    requestedChapters += chapterNumber
                    ReadNavigationSuggestionModel(
                        bookId = BookId.GEN,
                        chapterNumber = chapterNumber - 1,
                    )
                },
            )

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedStart)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(3, 2),
                actual = requestedChapters,
            )
        }

    @Test
    fun `GIVEN vertical reading off WHEN reaching the start THEN keeps the previous chapter placeholder away`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getPreviousChapter = { _, _, _ -> error("unused") })

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedStart)
            runCurrent()

            // Then
            assertFalse(viewModel.uiState.value.isLoadingPreviousChapter)
        }

    @Test
    fun `GIVEN the start of the reading order WHEN reaching it THEN keeps the previous chapter placeholder away`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isVerticalReadingEnabled = true)

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedStart)
            runCurrent()

            // Then
            assertFalse(viewModel.uiState.value.isLoadingPreviousChapter)
        }

    @Test
    fun `GIVEN a next chapter suggestion WHEN tapping it THEN opens it in place of the current chapter`() =
        runTest(testDispatcher) {
            // Given
            val next = ReadNavigationSuggestionModel(
                bookId = BookId.GEN,
                chapterNumber = 4,
            )
            prepareScenario(
                navigationSuggestions = ReadNavigationSuggestionsModel(
                    previous = null,
                    next = next,
                ),
                isWholeChapterRead = { chapterNumber, _ -> chapterNumber == 4 },
            )

            // When
            viewModel.onEvent(ReadUiEvent.OnNavigationSuggestionClick(next))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.NavigateReplacingTop(
                        ReadNavRoute(
                            bookId = BookId.GEN.name,
                            chapterNumber = 4,
                            isChapterRead = true,
                            isFromBookDetails = false,
                            targetVerseNumbers = emptyList(),
                        ),
                    ),
                ),
                actual = commands,
            )
            assertTrue(trackedEvents.contains("reading_suggestion_clicked"))
        }

    @Test
    fun `GIVEN a selected verse WHEN opening a suggested chapter THEN drops the selection first`() =
        runTest(testDispatcher) {
            // Given
            val next = ReadNavigationSuggestionModel(
                bookId = BookId.GEN,
                chapterNumber = 4,
            )
            prepareScenario(
                navigationSuggestions = ReadNavigationSuggestionsModel(
                    previous = null,
                    next = next,
                ),
                isWholeChapterRead = { _, _ -> false },
            )
            viewModel.onEvent(verseClick(2))

            // When
            viewModel.onEvent(ReadUiEvent.OnNavigationSuggestionClick(next))
            runCurrent()

            // Then
            assertIs<NavigationCommand.NavigateReplacingTop>(commands.last())
            assertNull(selectionsAtCommands.last())
        }

    @Test
    fun `GIVEN an open chapter WHEN a verse of another chapter is selected THEN does not open the panel`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            selectionStore.toggle(
                chapter = testChapter.copy(chapterNumber = 4),
                verseNumber = 1,
            )
            runCurrent()

            // Then
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a selection made in another chapter WHEN clearing the reader THEN keeps it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        selectionStore.toggle(
            chapter = testChapter.copy(chapterNumber = 4),
            verseNumber = 1,
        )

        // When
        viewModelStore.clear()

        // Then
        assertEquals(
            expected = listOf(1),
            actual = selectionStore.selection.value?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN a selection made in the reader WHEN clearing the reader THEN drops it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(verseClick(2))

        // When
        viewModelStore.clear()

        // Then
        assertNull(selectionStore.selection.value)
    }

    @Test
    fun `GIVEN a previous chapter suggestion WHEN tapping it THEN tracks the tap as going back`() =
        runTest(testDispatcher) {
            // Given
            val previous = ReadNavigationSuggestionModel(
                bookId = BookId.GEN,
                chapterNumber = 2,
            )
            prepareScenario(
                navigationSuggestions = ReadNavigationSuggestionsModel(
                    previous = previous,
                    next = null,
                ),
                isWholeChapterRead = { _, _ -> false },
            )

            // When
            viewModel.onEvent(ReadUiEvent.OnNavigationSuggestionClick(previous))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<Map<String, Any>>(
                    mapOf(
                        "direction" to "previous",
                        "book_id" to "gen",
                        "chapter_number" to 2,
                    ),
                ),
                actual = trackedEventParams
                    .filter { (name, _) -> name == "reading_suggestion_clicked" }
                    .map { (_, params) -> params },
            )
        }

    @Test
    fun `GIVEN an open chapter WHEN dismissing the ruler THEN turns the focus aids off`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(ReadUiEvent.OnRulerDismissClick)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(ReaderFocusAid.NONE),
            actual = focusAidWrites,
        )
        assertTrue(trackedEvents.contains("reader_focus_aid_changed"))
    }

    @Test
    fun `GIVEN an open chapter WHEN opening more options THEN only tracks the menu opening`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val stateBefore = viewModel.uiState.value
            val eventsBefore = trackedEventParams.toList()

            // When
            viewModel.onEvent(ReadUiEvent.OnMoreOptionsClick)
            runCurrent()

            // Then
            assertEquals(
                expected = eventsBefore + ("reader_more_options_opened" to emptyMap()),
                actual = trackedEventParams,
            )
            assertEquals(
                expected = stateBefore,
                actual = viewModel.uiState.value,
            )
            assertEquals(
                expected = emptyList(),
                actual = commands,
            )
            assertEquals(
                expected = emptyList(),
                actual = focusAidWrites,
            )
            assertEquals(
                expected = emptyList(),
                actual = verticalReadingWrites,
            )
        }

    @Test
    fun `GIVEN an open chapter WHEN selecting annotations in more options THEN opens the annotations screen`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(ReadUiEvent.OnMoreOptionSelect(ReaderMoreOption.ANNOTATIONS))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(NavigationCommand.Navigate(AnnotationsNavRoute)),
                actual = commands,
            )
            assertEquals(
                expected = listOf<Map<String, Any>>(mapOf("option" to "annotations")),
                actual = trackedEventParams
                    .filter { (name, _) -> name == "reader_more_option_selected" }
                    .map { (_, params) -> params },
            )
        }

    @Test
    fun `GIVEN vertical reading on WHEN selecting vertical reading in more options THEN turns it off`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isVerticalReadingEnabled = true)

            // When
            viewModel.onEvent(ReadUiEvent.OnMoreOptionSelect(ReaderMoreOption.VERTICAL_READING))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(false),
                actual = verticalReadingWrites,
            )
            assertEquals(
                expected = listOf<Map<String, Any>>(
                    mapOf(
                        "is_enabled" to false,
                        "source" to "more_options",
                    ),
                ),
                actual = trackedEventParams
                    .filter { (name, _) -> name == "reader_vertical_reading_toggled" }
                    .map { (_, params) -> params },
            )
        }

    @Test
    fun `GIVEN a paused version download WHEN tapping download THEN resumes it and asks to notify its progress`() =
        runTest(testDispatcher) {
            // Given
            val downloader = RecordingBibleVersionDownloaderFacade()
            prepareScenario(
                content = ReadContentUiState.Error.ChapterNotFound(
                    errorUiEvent = ReadUiEvent.ManageBibleVersions,
                    selectedBibleVersionName = "Almeida",
                    downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.5f),
                    versionSizeInBytes = null,
                ),
                downloaderFacade = downloader,
                getSelectedVersionIdFlow = { flowOf("ACF") },
            )

            // When
            viewModel.onEvent(ReadUiEvent.OnDownloadSelectedVersionClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf("ACF"),
                actual = downloader.downloadedVersionIds,
            )
            assertEquals(
                expected = 1,
                actual = notificationPermissionRequests,
            )
            assertTrue(trackedEvents.contains("bible_version_download_started"))
        }

    @Test
    fun `GIVEN the missing chapter error WHEN managing versions THEN opens the version manager`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(ReadUiEvent.ManageBibleVersions)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(NavigationCommand.Navigate(BibleVersionSelectorRoute)),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN a wide window WHEN a chapter comes into view THEN shows its study beside the text`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = true))

            // When
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                ),
            )
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 8,
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(7, 8).map { chapterNumber ->
                    NavigationCommand.Navigate(
                        ChapterStudyNavRoute(
                            bookId = "EXO",
                            chapterNumber = chapterNumber,
                            isCompanion = true,
                        ),
                    )
                },
                actual = commands,
            )
            assertTrue(viewModel.uiState.value.isChapterStudyBeside)
        }

    @Test
    fun `GIVEN a narrow window WHEN a chapter comes into view THEN opens no study`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = false))

        // When
        viewModel.onEvent(
            ReadUiEvent.OnVisibleChapterChanged(
                bookId = BookId.EXO,
                chapterNumber = 7,
            ),
        )
        runCurrent()

        // Then
        assertTrue(commands.isEmpty())
        assertFalse(viewModel.uiState.value.isChapterStudyBeside)
    }

    @Test
    fun `GIVEN a narrow window WHEN chapters come into view THEN prefetches the study status of each`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = false))

            // When
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                ),
            )
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 8,
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(7, 8).map { chapterNumber ->
                    ChapterStudyTargetModel(
                        bookId = BookId.EXO,
                        chapterNumber = chapterNumber,
                    )
                },
                actual = prefetchedChapterStudyTargets,
            )
        }

    @Test
    fun `GIVEN a narrow window WHEN a chapter comes into view THEN shows the badge of its study`() =
        runTest(testDispatcher) {
            // Given
            val target = ChapterStudyTargetModel(
                bookId = BookId.EXO,
                chapterNumber = 7,
            )
            chapterStudyBadges.value = mapOf(target to ChapterStudyBadgeModel.Free(remaining = 2))
            prepareScenario()
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = false))

            // When
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = ReadChapterStudyBadgeUiModel(
                    chapter = ChapterLocationModel(
                        bookId = BookId.EXO,
                        chapterNumber = 7,
                    ),
                    badge = ChapterStudyBadgeModel.Free(remaining = 2),
                ),
                actual = viewModel.uiState.value.chapterStudyBadge,
            )
        }

    @Test
    fun `GIVEN a slow status prefetch WHEN a chapter comes into view THEN shows the badge before it ends`() =
        runTest(testDispatcher) {
            // Given
            val target = ChapterStudyTargetModel(
                bookId = BookId.EXO,
                chapterNumber = 7,
            )
            chapterStudyBadges.value = mapOf(target to ChapterStudyBadgeModel.Pro)
            prepareScenario(prefetchChapterStudyStatus = { awaitCancellation() })
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = false))

            // When
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = ReadChapterStudyBadgeUiModel(
                    chapter = ChapterLocationModel(
                        bookId = BookId.EXO,
                        chapterNumber = 7,
                    ),
                    badge = ChapterStudyBadgeModel.Pro,
                ),
                actual = viewModel.uiState.value.chapterStudyBadge,
            )
        }

    @Test
    fun `GIVEN a shown study badge WHEN the study moves beside the reader THEN clears the badge`() =
        runTest(testDispatcher) {
            // Given
            val target = ChapterStudyTargetModel(
                bookId = BookId.EXO,
                chapterNumber = 7,
            )
            chapterStudyBadges.value = mapOf(target to ChapterStudyBadgeModel.Free(remaining = 2))
            prepareScenario()
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = false))
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                ),
            )
            runCurrent()

            // When
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = true))
            runCurrent()

            // Then
            assertNull(viewModel.uiState.value.chapterStudyBadge)
        }

    @Test
    fun `GIVEN a shown study badge WHEN it has nothing to tell anymore THEN prefetches the status again`() =
        runTest(testDispatcher) {
            // Given
            val target = ChapterStudyTargetModel(
                bookId = BookId.EXO,
                chapterNumber = 7,
            )
            chapterStudyBadges.value = mapOf(target to ChapterStudyBadgeModel.Free(remaining = 2))
            prepareScenario()
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = false))
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                ),
            )
            runCurrent()

            // When
            chapterStudyBadges.value = emptyMap()
            runCurrent()

            // Then
            assertNull(viewModel.uiState.value.chapterStudyBadge)
            assertEquals(
                expected = listOf(target, target),
                actual = prefetchedChapterStudyTargets,
            )
        }

    @Test
    fun `GIVEN a pending prefetch WHEN the next chapter comes into view THEN cancels the pending prefetch`() =
        runTest(testDispatcher) {
            // Given
            val cancelledTargets = mutableListOf<ChapterStudyTargetModel>()
            prepareScenario(
                prefetchChapterStudyStatus = { target ->
                    try {
                        awaitCancellation()
                    } catch (exception: CancellationException) {
                        cancelledTargets += target
                        throw exception
                    }
                },
            )
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = false))
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                ),
            )

            // When
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 8,
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    ChapterStudyTargetModel(
                        bookId = BookId.EXO,
                        chapterNumber = 7,
                    ),
                ),
                actual = cancelledTargets,
            )
        }

    @Test
    fun `GIVEN a wide window WHEN a chapter comes into view THEN prefetches no study status`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = true))

            // When
            viewModel.onEvent(
                ReadUiEvent.OnVisibleChapterChanged(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                ),
            )
            runCurrent()

            // Then
            assertTrue(prefetchedChapterStudyTargets.isEmpty())
        }

    @Test
    fun `GIVEN paged reading and a known badge WHEN the chapter comes into view THEN lists its badge`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 3))
            prepareScenario()

            // When
            showGenesisChapter(3)

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Free(remaining = 3),
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN paged reading and no known badge WHEN the chapter comes into view THEN lists no badge`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            showGenesisChapter(3)

            // Then
            assertTrue(
                viewModel.uiState.value.chapterStudyBadges
                    .isEmpty(),
            )
        }

    @Test
    fun `GIVEN vertical reading with known badges WHEN chapters load below and above THEN lists a badge for each`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(2) to ChapterStudyBadgeModel.Generated,
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2),
                genesisTarget(4) to ChapterStudyBadgeModel.Pro,
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            viewModel.onEvent(ReadUiEvent.OnReachedStart)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 2,
                        badge = ChapterStudyBadgeModel.Generated,
                    ),
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Free(remaining = 2),
                    ),
                    genesisBadge(
                        chapterNumber = 4,
                        badge = ChapterStudyBadgeModel.Pro,
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN vertical reading WHEN a chapter with no known badge loads below THEN leaves it out of the list`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2))
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Free(remaining = 2),
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN vertical reading and only the chapter below with a known badge WHEN it loads THEN lists that badge`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(genesisTarget(4) to ChapterStudyBadgeModel.Pro)
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 4,
                        badge = ChapterStudyBadgeModel.Pro,
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN a listed badge with 2 free studies WHEN one is spent THEN lists the badge with 1 free study`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2))
            prepareScenario()
            showGenesisChapter(3)

            // When
            chapterStudyBadges.value = mapOf(genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 1))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Free(remaining = 1),
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN a listed badge of a chapter out of view WHEN its study is generated THEN lists it as generated`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2),
                genesisTarget(4) to ChapterStudyBadgeModel.Free(remaining = 2),
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // When
            chapterStudyBadges.value = mapOf(
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 1),
                genesisTarget(4) to ChapterStudyBadgeModel.Generated,
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Free(remaining = 1),
                    ),
                    genesisBadge(
                        chapterNumber = 4,
                        badge = ChapterStudyBadgeModel.Generated,
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN a listed badge of a chapter out of view WHEN it has nothing to tell anymore THEN drops it`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2),
                genesisTarget(4) to ChapterStudyBadgeModel.Free(remaining = 2),
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // When
            chapterStudyBadges.value = mapOf(genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Free(remaining = 2),
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN vertical reading with a chapter loaded below WHEN one more is appended THEN its badge joins the list`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(3) to ChapterStudyBadgeModel.Pro,
                genesisTarget(4) to ChapterStudyBadgeModel.Pro,
                genesisTarget(5) to ChapterStudyBadgeModel.Generated,
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Pro,
                    ),
                    genesisBadge(
                        chapterNumber = 4,
                        badge = ChapterStudyBadgeModel.Pro,
                    ),
                    genesisBadge(
                        chapterNumber = 5,
                        badge = ChapterStudyBadgeModel.Generated,
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN vertical reading WHEN a third chapter loads below THEN it is too far away for a badge`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = (3..6).associate { chapterNumber ->
                genesisTarget(chapterNumber) to ChapterStudyBadgeModel.Pro
            }
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)

            // When
            repeat(3) {
                viewModel.onEvent(ReadUiEvent.OnReachedEnd)
                runCurrent()
            }

            // Then
            assertEquals(
                expected = (3..5).map { chapterNumber ->
                    genesisBadge(
                        chapterNumber = chapterNumber,
                        badge = ChapterStudyBadgeModel.Pro,
                    )
                },
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN vertical reading WHEN the reader scrolls to the chapter below THEN keeps the badge of every chapter`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2),
                genesisTarget(4) to ChapterStudyBadgeModel.Generated,
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // When
            showGenesisChapter(4)

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Free(remaining = 2),
                    ),
                    genesisBadge(
                        chapterNumber = 4,
                        badge = ChapterStudyBadgeModel.Generated,
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN two chapters loaded above WHEN a chapter loads below THEN lists the badge of the chapter below too`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = (1..4).associate { chapterNumber ->
                genesisTarget(chapterNumber) to ChapterStudyBadgeModel.Pro
            }
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)
            repeat(2) {
                viewModel.onEvent(ReadUiEvent.OnReachedStart)
                runCurrent()
            }

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // Then
            assertEquals(
                expected = (1..4).map { chapterNumber ->
                    genesisBadge(
                        chapterNumber = chapterNumber,
                        badge = ChapterStudyBadgeModel.Pro,
                    )
                },
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN listed study badges WHEN the study moves beside the reader THEN lists no badge`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2),
                genesisTarget(4) to ChapterStudyBadgeModel.Pro,
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // When
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = true))
            runCurrent()

            // Then
            assertTrue(
                viewModel.uiState.value.chapterStudyBadges
                    .isEmpty(),
            )
        }

    @Test
    fun `GIVEN the study beside the reader WHEN the window is narrow again THEN lists the badges again`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2),
                genesisTarget(4) to ChapterStudyBadgeModel.Pro,
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = true))
            runCurrent()

            // When
            viewModel.onEvent(ReadUiEvent.OnWidthClassChanged(isWide = false))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisBadge(
                        chapterNumber = 3,
                        badge = ChapterStudyBadgeModel.Free(remaining = 2),
                    ),
                    genesisBadge(
                        chapterNumber = 4,
                        badge = ChapterStudyBadgeModel.Pro,
                    ),
                ),
                actual = shownStudyBadges(),
            )
        }

    @Test
    fun `GIVEN a chapter in view WHEN chapters load below and above THEN prefetches only the status of that one`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(2) to ChapterStudyBadgeModel.Free(remaining = 2),
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2),
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)

            // When
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            viewModel.onEvent(ReadUiEvent.OnReachedStart)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(genesisTarget(3)),
                actual = prefetchedChapterStudyTargets,
            )
        }

    @Test
    fun `GIVEN a listed badge of a chapter out of view WHEN it has nothing to tell THEN prefetches nothing for it`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyBadges.value = mapOf(
                genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2),
                genesisTarget(4) to ChapterStudyBadgeModel.Free(remaining = 2),
            )
            prepareScenario(
                isVerticalReadingEnabled = true,
                getNextChapter = nextGenesisChapter,
                getPreviousChapter = previousGenesisChapter,
            )
            showGenesisChapter(3)
            viewModel.onEvent(ReadUiEvent.OnReachedEnd)
            runCurrent()

            // When
            chapterStudyBadges.value = mapOf(genesisTarget(3) to ChapterStudyBadgeModel.Free(remaining = 2))
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(genesisTarget(3)),
                actual = prefetchedChapterStudyTargets,
            )
        }

    private fun TestScope.showGenesisChapter(chapterNumber: Int) {
        viewModel.onEvent(
            ReadUiEvent.OnVisibleChapterChanged(
                bookId = BookId.GEN,
                chapterNumber = chapterNumber,
            ),
        )
        runCurrent()
    }

    // The order of the list is not part of what the reader promises: each card looks its own chapter up.
    private fun shownStudyBadges(): List<ReadChapterStudyBadgeUiModel> = viewModel.uiState.value.chapterStudyBadges
        .sortedBy { it.chapter.chapterNumber }

    private fun genesisTarget(chapterNumber: Int): ChapterStudyTargetModel = ChapterStudyTargetModel(
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
    )

    private fun genesisBadge(
        chapterNumber: Int,
        badge: ChapterStudyBadgeModel,
    ): ReadChapterStudyBadgeUiModel = ReadChapterStudyBadgeUiModel(
        chapter = ChapterLocationModel(
            bookId = BookId.GEN,
            chapterNumber = chapterNumber,
        ),
        badge = badge,
    )

    @Test
    fun `GIVEN an open chapter study WHEN clicking the study entry THEN opens the study of that chapter`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getChapterStudyAccess = { ChapterStudyAccessModel.OPEN })

            // When
            viewModel.onEvent(
                ReadUiEvent.OnChapterStudyClick(
                    bookId = BookId.EXO,
                    chapterNumber = 7,
                    source = ChapterStudyEntrySource.CHAPTER_END,
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        ChapterStudyNavRoute(
                            bookId = "EXO",
                            chapterNumber = 7,
                            isCompanion = false,
                        ),
                    ),
                ),
                actual = commands,
            )
            assertEquals(
                expected = listOf(
                    ChapterStudyTargetModel(
                        bookId = BookId.EXO,
                        chapterNumber = 7,
                    ),
                ),
                actual = chapterStudyAccessTargets,
            )
            assertEquals(
                expected = listOf<Map<String, Any>>(
                    mapOf(
                        "book_id" to "EXO",
                        "chapter_number" to 7,
                        "source" to "chapter_end",
                    ),
                ),
                actual = trackedEventParams
                    .filter { (name, _) -> name == "chapter_study_entry_clicked" }
                    .map { (_, params) -> params },
            )
        }

    @Test
    fun `GIVEN a signed out reader WHEN clicking the study entry THEN warns that the study needs a login`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getChapterStudyAccess = { ChapterStudyAccessModel.LOGIN_REQUIRED })

            // When
            viewModel.onEvent(chapterStudyClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(LoginWarningNavRoute(reason = "chapter_study")),
                ),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN the free studies used up WHEN clicking the study entry THEN opens the paywall teaser`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getChapterStudyAccess = { ChapterStudyAccessModel.LIMIT_REACHED })

            // When
            viewModel.onEvent(chapterStudyClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(PaywallTeaserNavRoute(PaywallTeaserReason.CHAPTER_STUDY_LIMIT)),
                ),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN no free study left but a video on offer WHEN clicking the study entry THEN opens the unlock sheet`() =
        runTest(testDispatcher) {
            // Given
            isRewardedUnlockOffered = true
            chapterStudyQuota = ChapterStudyQuotaModel(
                freeLimit = 3,
                remainingFree = 0,
                isUnlocked = false,
                rewardedRemainingToday = 2,
            )
            prepareScenario(getChapterStudyAccess = { ChapterStudyAccessModel.LIMIT_REACHED })

            // When
            viewModel.onEvent(chapterStudyClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        StudyUnlockNavRoute(
                            surface = StudyUnlockSurface.CHAPTER_STUDY,
                            paywallSource = PaywallEntrySource.CHAPTER_STUDY,
                            requestKey = READER_REQUEST_KEY,
                            rewardedRemainingToday = 2,
                            canUnlockWithoutVideo = false,
                        ),
                    ),
                ),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN the unlock sheet from the reader WHEN the reward is earned THEN starts a rewarded study and opens it`() =
        runTest(testDispatcher) {
            // Given
            isRewardedUnlockOffered = true
            prepareScenario(getChapterStudyAccess = { ChapterStudyAccessModel.LIMIT_REACHED })
            viewModel.onEvent(chapterStudyClick)
            runCurrent()

            // When
            studyUnlockResultStore.publishEarned(READER_REQUEST_KEY)
            runCurrent()

            // Then
            assertEquals(listOf(true), chapterStudyCoordinator.startedRewardFlags)
            assertEquals(chapterStudyCommand, commands.last())
        }

    @Test
    fun `GIVEN an unserved reward WHEN clicking the study entry THEN retries it without another video`() =
        runTest(testDispatcher) {
            // Given
            chapterStudyCoordinator.unservedRewardTargets += ChapterStudyTargetModel(
                bookId = BookId.GEN,
                chapterNumber = 3,
            )
            prepareScenario(getChapterStudyAccess = { ChapterStudyAccessModel.LIMIT_REACHED })

            // When
            viewModel.onEvent(chapterStudyClick)
            runCurrent()

            // Then
            assertEquals(listOf(true), chapterStudyCoordinator.startedRewardFlags)
            assertEquals(listOf(chapterStudyCommand), commands)
        }

    @Test
    fun `GIVEN the access check fails WHEN clicking the study entry THEN opens the study anyway`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getChapterStudyAccess = { error("offline") })

            // When
            viewModel.onEvent(chapterStudyClick)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(chapterStudyCommand),
                actual = commands,
            )
            assertFalse(viewModel.uiState.value.isOpeningChapterStudy)
        }

    @Test
    fun `GIVEN the access still resolving WHEN clicking the study entry again THEN ignores the second click`() =
        runTest(testDispatcher) {
            // Given
            val access = CompletableDeferred<ChapterStudyAccessModel>()
            prepareScenario(getChapterStudyAccess = { access.await() })
            viewModel.onEvent(chapterStudyClick)
            runCurrent()
            val isOpeningWhileResolving = viewModel.uiState.value.isOpeningChapterStudy

            // When
            viewModel.onEvent(chapterStudyClick)
            access.complete(ChapterStudyAccessModel.OPEN)
            runCurrent()

            // Then
            assertTrue(isOpeningWhileResolving)
            assertEquals(
                expected = 1,
                actual = chapterStudyAccessTargets.size,
            )
            assertEquals(
                expected = listOf(chapterStudyCommand),
                actual = commands,
            )
            assertFalse(viewModel.uiState.value.isOpeningChapterStudy)
        }

    @Test
    fun `GIVEN a pending verse focus on the chapter shown WHEN it is requested THEN focuses it and consumes it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            pendingVerseFocusStore.request(
                PendingVerseFocusModel(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                    verseNumbers = listOf(2, 3),
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = VerseFocusUiModel(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                    verseNumbers = listOf(2, 3),
                ),
                actual = viewModel.uiState.value.verseFocus,
            )
            assertNull(pendingVerseFocusStore.pending.value)
        }

    @Test
    fun `GIVEN a pending verse focus on another chapter WHEN it is requested THEN leaves it for that chapter`() =
        runTest(testDispatcher) {
            // Given
            val pending = PendingVerseFocusModel(
                bookId = BookId.GEN,
                chapterNumber = 4,
                verseNumbers = listOf(1),
            )
            prepareScenario()

            // When
            pendingVerseFocusStore.request(pending)
            runCurrent()

            // Then
            assertNull(viewModel.uiState.value.verseFocus)
            assertEquals(
                expected = pending,
                actual = pendingVerseFocusStore.pending.value,
            )
        }

    @Test
    fun `GIVEN a pending verse focus while the chapter is not loaded WHEN it is requested THEN leaves it pending`() =
        runTest(testDispatcher) {
            // Given
            val pending = PendingVerseFocusModel(
                bookId = BookId.GEN,
                chapterNumber = 3,
                verseNumbers = listOf(1),
            )
            prepareScenario(content = ReadContentUiState.Loading)

            // When
            pendingVerseFocusStore.request(pending)
            runCurrent()

            // Then
            assertNull(viewModel.uiState.value.verseFocus)
            assertEquals(
                expected = pending,
                actual = pendingVerseFocusStore.pending.value,
            )
        }

    private fun TestScope.prepareScenario(
        toggleWholeChapterReadStatus: ToggleWholeChapterReadStatus = ToggleWholeChapterReadStatus {
            _,
            _,
            ->
            error("unused")
        },
        getCompletedDayForChapter: GetCompletedDayForChapter = GetCompletedDayForChapter { _, _ ->
            error("unused")
        },
        dayCompletionCandidates: Map<ChapterLocationModel, PlanDayLocationModel> = emptyMap(),
        studySuggestionSettings: StudySuggestionSettingsModel = StudySuggestionSettingsModel(
            isEnabled = true,
            mode = StudySuggestionMode.DIALOG,
        ),
        isVerticalReadingEnabled: Boolean = false,
        targetVerseNumbers: List<Int> = emptyList(),
        getNextChapter: GetNextChapter = GetNextChapter { _, _, _ -> null },
        getPreviousChapter: GetPreviousChapter = GetPreviousChapter { _, _, _ -> null },
        navigationSuggestions: ReadNavigationSuggestionsModel = ReadNavigationSuggestionsModel(
            previous = null,
            next = null,
        ),
        content: ReadContentUiState? = null,
        isWholeChapterRead: IsWholeChapterRead = IsWholeChapterRead { _, _ -> error("unused") },
        downloaderFacade: BibleVersionDownloaderFacade = ThrowingBibleVersionDownloaderFacade,
        getSelectedVersionIdFlow: GetSelectedVersionIdFlow = GetSelectedVersionIdFlow { error("unused") },
        getChapterStudyAccess: GetChapterStudyAccess = GetChapterStudyAccess { error("unused") },
        prefetchChapterStudyStatus: PrefetchChapterStudyStatus = PrefetchChapterStudyStatus { },
    ) {
        pendingVerseFocusStore = PendingVerseFocusStore()
        chapterStudyAccessTargets = mutableListOf()
        prefetchedChapterStudyTargets = mutableListOf()
        prefetchedDays = mutableListOf()
        focusAidWrites = mutableListOf()
        verticalReadingWrites = mutableListOf()
        trackedEventParams = mutableListOf()
        notificationPermissionRequests = 0
        trackedEvents = mutableListOf()
        selectionStore = FakeVerseSelectionStore()
        val chapter = ReadChapterUiModel(
            chapter = testChapter,
            isRead = false,
            verses = (1..3).map { number ->
                VerseUiModel(
                    number = number,
                    heading = null,
                    text = "Verse $number",
                    isSelected = false,
                    highlightColor = null,
                    isSaved = false,
                    noteMark = null,
                )
            },
        )
        val data = MutableStateFlow(
            ReadDataUiModel(
                header = ReadHeaderUiModel(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                    isChapterRead = false,
                    navigationSuggestions = navigationSuggestions,
                    versionAbbreviation = Loadable.Loaded("ARC"),
                ),
                content = content ?: ReadContentUiState.Success(chapters = listOf(chapter)),
            ),
        )
        val settings = MutableStateFlow(
            ReaderSettingsModel(
                fontSizeSp = ReaderFontSize.DEFAULT,
                font = ReaderFont.LORA,
                isRulerEnabled = false,
                rulerLines = ReaderRulerLines.DEFAULT,
                isFocusedVerseEnabled = false,
                isVerticalReadingEnabled = isVerticalReadingEnabled,
                isNoteIconEnabled = true,
            ),
        )
        val studyUseCases = ReadStudyUseCases(
            prefetchDayStudyQuota = { day -> prefetchedDays += day },
            prefetchChapterStudyStatus = { target ->
                prefetchedChapterStudyTargets += target
                prefetchChapterStudyStatus(target)
            },
            getChapterStudyAccess = { target ->
                chapterStudyAccessTargets += target
                getChapterStudyAccess(target)
            },
            pendingVerseFocusStore = pendingVerseFocusStore,
            getChapterStudyQuota = { chapterStudyQuota },
            observeChapterStudyBadge = { target -> chapterStudyBadges.map { badges -> badges[target] } },
            chapterStudyGenerationCoordinator = chapterStudyCoordinator,
            prepareRewardedUnlockOffer = { isRewardedUnlockOffered },
            studyUnlockResultStore = studyUnlockResultStore,
        )
        val trackEvent = TrackEvent { name, params ->
            trackedEvents += name
            trackedEventParams += name to params
        }
        viewModelStore = ViewModelStore()
        viewModel = ViewModelProvider.create(
            store = viewModelStore,
            factory = viewModelFactory {
                initializer {
                    ReadViewModel(
                        route = ReadNavRoute(
                            bookId = BookId.GEN.name,
                            chapterNumber = 3,
                            isChapterRead = false,
                            isFromBookDetails = false,
                            targetVerseNumbers = targetVerseNumbers,
                        ),
                        observeReadData = FakeObserveReadData(data),
                        chapterUseCases = ReadChapterUseCases(
                            toggleWholeChapterReadStatus = toggleWholeChapterReadStatus,
                            isWholeChapterRead = isWholeChapterRead,
                        ),
                        verticalChaptersFactory = ReadVerticalChaptersFactory(
                            getNextChapter = getNextChapter,
                            getPreviousChapter = getPreviousChapter,
                        ),
                        dayCompletionFactory = ReadDayCompletionFactory(
                            navigator = navigator,
                            getCompletedDayForChapter = getCompletedDayForChapter,
                            observeStudySuggestionSettings = { flowOf(studySuggestionSettings) },
                        ),
                        observeDayCompletionCandidates = ObserveDayCompletionCandidates {
                            flowOf(
                                dayCompletionCandidates,
                            )
                        },
                        studyUseCases = studyUseCases,
                        chapterStudyOpener = ReadChapterStudyOpener(
                            studyUseCases = studyUseCases,
                            navigator = navigator,
                            trackEvent = trackEvent,
                        ),
                        chapterStudyBadgeLoader = ReadChapterStudyBadgeLoader(studyUseCases),
                        uiStateMapper = ReadUiStateMapper(),
                        requestLoginNudgeIfNeeded = { },
                        downloaderFacade = downloaderFacade,
                        getSelectedVersionIdFlow = getSelectedVersionIdFlow,
                        requestDownloadNotificationPermission = { notificationPermissionRequests++ },
                        observeReaderSettings = { settings },
                        moreOptionsHandler = ReadMoreOptionsHandler(
                            navigator = navigator,
                            observeReaderSettings = { settings },
                            setReaderFocusAid = { focusAid -> focusAidWrites += focusAid },
                            setReaderVerticalReading = { isEnabled -> verticalReadingWrites += isEnabled },
                            trackEvent = trackEvent,
                        ),
                        observeVerseSelection = { selectionStore.selection },
                        toggleVerseSelection = { chapter, verseNumber ->
                            selectionStore.toggle(
                                chapter = chapter,
                                verseNumber = verseNumber,
                            )
                        },
                        clearVerseSelection = { selectionStore.clear() },
                        navigator = navigator,
                        trackEvent = trackEvent,
                        platform = Platform.Android,
                    )
                }
            },
        )[ReadViewModel::class]
        val collectedSelections = mutableListOf<VerseSelection?>()
        selectionsAtCommands = collectedSelections
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch {
                navigator.commands.collect { command ->
                    collected += command
                    collectedSelections += selectionStore.selection.value
                }
            }
        }
    }

    private companion object {
        const val READER_REQUEST_KEY = "reader_chapter_study|GEN|3"
    }
}

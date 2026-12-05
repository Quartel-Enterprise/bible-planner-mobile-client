package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateBookReadStatusUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookDetailsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val defaultLocale: Locale = Locale.getDefault()
    private lateinit var database: AppDatabase
    private lateinit var viewModel: BookDetailsViewModel
    private lateinit var repository: FakeBooksRepository
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>
    private lateinit var reviewTriggers: MutableStateFlow<List<ReviewTrigger>>
    private lateinit var loginNudgeRequests: MutableStateFlow<Int>

    private val genesis = BookDataModel(
        id = BookId.GEN,
        chapters = listOf(
            chapter(
                number = 1,
                isRead = true,
            ),
            chapter(
                number = 2,
                isRead = false,
            ),
        ),
        isRead = false,
        isFavorite = false,
    )

    private val finishedGenesis = genesis.copy(chapters = genesis.chapters.map { it.copy(isRead = true) })

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        Locale.setDefault(Locale.US)
        database = Room
            .inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
    }

    @AfterTest
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun `GIVEN a partially read book WHEN opening THEN shows its progress and category`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = successState()

        // Then
        assertEquals(
            BookDetailsUiState.Success(
                id = BookId.GEN,
                chapters = genesis.chapters,
                progress = 0.5f,
                readChaptersCount = 1,
                totalChaptersCount = 2,
                readPercentage = 50,
                areAllChaptersRead = false,
                isFavorite = false,
                bookGroup = BookGroup.Pentateuch,
                isSynopsisExpanded = false,
                isConfirmingUnmarkAll = false,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a partially read book WHEN watching the state THEN reports its progress`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val states = mutableListOf<BookDetailsUiState>()

        // When
        val watch = viewModel.stateWatcher.observe { states += it }

        // Then
        assertEquals(1, (states.last() as BookDetailsUiState.Success).readChaptersCount)
        watch.cancel()
    }

    @Test
    fun `GIVEN a book without chapters WHEN opening THEN shows no progress and not completed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = genesis.copy(chapters = emptyList()))

            // When
            val state = successState()

            // Then
            assertEquals(0f, state.progress)
            assertEquals(0, state.readPercentage)
            assertFalse(state.areAllChaptersRead)
        }

    @Test
    fun `GIVEN one of three chapters read WHEN opening THEN rounds the read percentage down`() =
        runTest(testDispatcher) {
            // Given
            val chapters = listOf(
                chapter(
                    number = 1,
                    isRead = true,
                ),
                chapter(
                    number = 2,
                    isRead = false,
                ),
                chapter(
                    number = 3,
                    isRead = false,
                ),
            )
            prepareScenario(book = genesis.copy(chapters = chapters))

            // When
            val state = successState()

            // Then
            assertEquals(33, state.readPercentage)
        }

    @Test
    fun `GIVEN an unknown book WHEN opening THEN keeps loading`() = runTest(testDispatcher) {
        // Given
        prepareScenario(book = null)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(BookDetailsUiState.Loading, state)
    }

    @Test
    fun `GIVEN the book is still loading WHEN interacting THEN ignores every action`() = runTest(testDispatcher) {
        // Given
        prepareScenario(book = null)

        // When
        sendEvent(BookDetailsUiEvent.OnToggleFavorite)
        sendEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded)
        sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(repository.favoriteUpdates.isEmpty())
        assertEquals(BookDetailsUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN an unfinished book WHEN its last chapter is read THEN requests a review`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        repository.books.value = listOf(genesis.copy(chapters = genesis.chapters.map { it.copy(isRead = true) }))
        val triggers = reviewTriggers.first(List<ReviewTrigger>::isNotEmpty)

        // Then
        assertEquals(listOf(ReviewTrigger.BOOK_COMPLETED), triggers)
    }

    @Test
    fun `GIVEN an already finished book WHEN opening THEN does not request a review`() = runTest(testDispatcher) {
        // Given
        prepareScenario(book = genesis.copy(chapters = genesis.chapters.map { it.copy(isRead = true) }))

        // When
        val state = successState()

        // Then
        assertTrue(state.areAllChaptersRead)
        assertTrue(reviewTriggers.value.isEmpty())
    }

    @Test
    fun `GIVEN a collapsed synopsis WHEN toggling it THEN expands it and tracks the change`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded)

            // Then
            assertTrue(successState().isSynopsisExpanded)
            assertEquals(
                AnalyticsEventNames.SYNOPSIS_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "gen",
                    AnalyticsParams.IS_EXPANDED to true,
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN an expanded synopsis WHEN the book changes THEN keeps the synopsis expanded`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded)

            // When
            repository.books.value = listOf(genesis.copy(isFavorite = true))
            viewModel.uiState.first { (it as? BookDetailsUiState.Success)?.isFavorite == true }

            // Then
            assertTrue(successState().isSynopsisExpanded)
        }

    @Test
    fun `GIVEN a book that is not a favorite WHEN toggling the favorite THEN saves it and requests the login nudge`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BookDetailsUiEvent.OnToggleFavorite)

            // Then
            assertEquals(listOf(BookId.GEN to true), repository.favoriteUpdates)
            assertEquals(1, loginNudgeRequests.value)
            assertEquals(
                AnalyticsEventNames.BOOK_FAVORITE_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "gen",
                    AnalyticsParams.IS_FAVORITE to true,
                    AnalyticsParams.SOURCE to "book_details",
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN an unfinished book WHEN marking all as read THEN marks every chapter and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            seedGenesisChapters()

            // When
            sendEvent(BookDetailsUiEvent.OnMarkAllReadClick)
            loginNudgeRequests.first { it == 1 }

            // Then
            assertTrue(database.chapterDao().getChaptersByBookId("GEN").all(ChapterEntity::isRead))
            assertEquals(
                AnalyticsEventNames.BOOK_READ_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "gen",
                    AnalyticsParams.IS_READ to true,
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a finished book WHEN marking all as read THEN asks nothing and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)

            // When
            sendEvent(BookDetailsUiEvent.OnMarkAllReadClick)
            runCurrent()

            // Then
            assertEquals(
                expected = false,
                actual = successState().isConfirmingUnmarkAll,
            )
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN an unfinished book WHEN toggling all chapters THEN marks every chapter as read`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            seedGenesisChapters()

            // When
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)
            loginNudgeRequests.first { it == 1 }

            // Then
            assertTrue(database.chapterDao().getChaptersByBookId("GEN").all(ChapterEntity::isRead))
            assertEquals(
                AnalyticsEventNames.BOOK_READ_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "gen",
                    AnalyticsParams.IS_READ to true,
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a finished book WHEN confirming to unmark it THEN marks every chapter as unread`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            seedGenesisChapters()

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllConfirm)
            loginNudgeRequests.first { it == 1 }

            // Then
            assertTrue(database.chapterDao().getChaptersByBookId("GEN").none(ChapterEntity::isRead))
        }

    @Test
    fun `GIVEN a finished book WHEN opening THEN does not ask to unmark it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(book = finishedGenesis)

        // When
        val state = successState()

        // Then
        assertFalse(state.isConfirmingUnmarkAll)
    }

    @Test
    fun `GIVEN an unfinished book WHEN toggling all chapters THEN does not ask anything`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        seedGenesisChapters()

        // When
        sendEvent(BookDetailsUiEvent.OnToggleAllChapters)
        loginNudgeRequests.first { it == 1 }

        // Then
        assertFalse(successState().isConfirmingUnmarkAll)
    }

    @Test
    fun `GIVEN a finished book WHEN toggling all chapters THEN asks before unmarking and keeps the book as it is`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            seedGenesisChapters()

            // When
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // Then
            assertTrue(successState().isConfirmingUnmarkAll)
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_SHOWN to mapOf<String, Any>(
                        AnalyticsParams.BOOK_ID to "gen",
                    ),
                ),
                trackedEvents,
            )
            assertTrue(database.chapterDao().getChaptersByBookId("GEN").all(ChapterEntity::isRead))
            assertEquals(0, loginNudgeRequests.value)
        }

    @Test
    fun `GIVEN the unmark question is showing WHEN toggling all chapters again THEN reports it shown once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // When
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // Then
            assertTrue(successState().isConfirmingUnmarkAll)
            assertEquals(
                listOf(AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_SHOWN),
                trackedEvents.map { it.first },
            )
        }

    @Test
    fun `GIVEN the unmark question is showing WHEN confirming THEN unmarks the book and closes the question`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            seedGenesisChapters()
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllConfirm)
            loginNudgeRequests.first { it == 1 }

            // Then
            assertFalse(successState().isConfirmingUnmarkAll)
            assertTrue(database.chapterDao().getChaptersByBookId("GEN").none(ChapterEntity::isRead))
            assertEquals(
                AnalyticsEventNames.BOOK_READ_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "gen",
                    AnalyticsParams.IS_READ to false,
                ),
                trackedEvents.last(),
            )
            assertEquals(2, trackedEvents.size)
        }

    @Test
    fun `GIVEN a finished book without the question showing WHEN confirming THEN tracks the book as unread`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            seedGenesisChapters()

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllConfirm)
            loginNudgeRequests.first { it == 1 }

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOK_READ_TOGGLED to mapOf<String, Any>(
                        AnalyticsParams.BOOK_ID to "gen",
                        AnalyticsParams.IS_READ to false,
                    ),
                ),
                trackedEvents,
            )
            assertFalse(successState().isConfirmingUnmarkAll)
        }

    @Test
    fun `GIVEN an unfinished book WHEN confirming to unmark it THEN changes nothing and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            seedGenesisChapters()

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllConfirm)

            // Then
            assertTrue(trackedEvents.isEmpty())
            assertEquals(0, loginNudgeRequests.value)
            assertEquals(
                listOf(true, false),
                database
                    .chapterDao()
                    .getChaptersByBookId(
                        "GEN",
                    ).sortedBy(ChapterEntity::number)
                    .map(ChapterEntity::isRead),
            )
        }

    @Test
    fun `GIVEN the unmark question is showing WHEN dismissing it THEN closes it and keeps the book as it is`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            seedGenesisChapters()
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllDismiss)

            // Then
            assertFalse(successState().isConfirmingUnmarkAll)
            assertEquals(
                AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_DISMISSED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "gen",
                ),
                trackedEvents.last(),
            )
            assertEquals(2, trackedEvents.size)
            assertTrue(database.chapterDao().getChaptersByBookId("GEN").all(ChapterEntity::isRead))
            assertEquals(0, loginNudgeRequests.value)
        }

    @Test
    fun `GIVEN the unmark question is not showing WHEN dismissing it THEN tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(book = finishedGenesis)

        // When
        sendEvent(BookDetailsUiEvent.OnUnmarkAllDismiss)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertFalse(successState().isConfirmingUnmarkAll)
    }

    @Test
    fun `GIVEN the unmark was just confirmed WHEN a dismissal follows THEN does not track a dismissal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            seedGenesisChapters()
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)
            sendEvent(BookDetailsUiEvent.OnUnmarkAllConfirm)
            loginNudgeRequests.first { it == 1 }

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllDismiss)

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_SHOWN,
                    AnalyticsEventNames.BOOK_READ_TOGGLED,
                ),
                trackedEvents.map { it.first },
            )
        }

    @Test
    fun `GIVEN the unmark question is showing WHEN a chapter becomes unread THEN closes it without a dismissal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // When
            repository.books.value = listOf(genesis)
            viewModel.uiState.first { (it as? BookDetailsUiState.Success)?.areAllChaptersRead == false }

            // Then
            assertFalse(successState().isConfirmingUnmarkAll)
            assertEquals(
                listOf(AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_SHOWN),
                trackedEvents.map { it.first },
            )
        }

    @Test
    fun `GIVEN the question closed by itself WHEN the book is finished again THEN does not ask again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)
            repository.books.value = listOf(genesis)
            viewModel.uiState.first { (it as? BookDetailsUiState.Success)?.areAllChaptersRead == false }

            // When
            repository.books.value = listOf(finishedGenesis)
            viewModel.uiState.first { (it as? BookDetailsUiState.Success)?.areAllChaptersRead == true }

            // Then
            assertFalse(successState().isConfirmingUnmarkAll)
        }

    @Test
    fun `GIVEN the unmark question is showing WHEN the book changes but stays finished THEN keeps asking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // When
            repository.books.value = listOf(finishedGenesis.copy(isFavorite = true))
            viewModel.uiState.first { (it as? BookDetailsUiState.Success)?.isFavorite == true }

            // Then
            assertTrue(successState().isConfirmingUnmarkAll)
        }

    @Test
    fun `GIVEN an expanded synopsis and the question showing WHEN a chapter becomes unread THEN keeps it expanded`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            sendEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded)
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // When
            repository.books.value = listOf(genesis)
            viewModel.uiState.first { (it as? BookDetailsUiState.Success)?.areAllChaptersRead == false }

            // Then
            assertTrue(successState().isSynopsisExpanded)
        }

    @Test
    fun `GIVEN an expanded synopsis WHEN asking to unmark and dismissing THEN keeps the synopsis expanded`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = finishedGenesis)
            sendEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded)
            sendEvent(BookDetailsUiEvent.OnToggleAllChapters)

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllDismiss)

            // Then
            assertTrue(successState().isSynopsisExpanded)
        }

    @Test
    fun `GIVEN the book is still loading WHEN answering the unmark question THEN ignores it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(book = null)

            // When
            sendEvent(BookDetailsUiEvent.OnUnmarkAllConfirm)
            sendEvent(BookDetailsUiEvent.OnUnmarkAllDismiss)

            // Then
            assertTrue(trackedEvents.isEmpty())
            assertEquals(0, loginNudgeRequests.value)
            assertEquals(BookDetailsUiState.Loading, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN an unread chapter WHEN clicking it THEN opens the reader on that chapter`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sendEvent(BookDetailsUiEvent.OnChapterClick(chapterNumber = 2))

        // Then
        assertEquals(
            listOf<NavigationCommand>(
                NavigationCommand.Navigate(
                    ReadNavRoute(
                        bookId = "GEN",
                        chapterNumber = 2,
                        isChapterRead = false,
                        isFromBookDetails = true,
                        targetVerseNumbers = emptyList(),
                    ),
                ),
            ),
            commands,
        )
        assertEquals(
            AnalyticsEventNames.CHAPTER_CLICKED to mapOf<String, Any>(
                AnalyticsParams.CHAPTER_NUMBER to 2,
                AnalyticsParams.SOURCE to "book_details",
            ),
            trackedEvents.single(),
        )
    }

    @Test
    fun `GIVEN a chapter the book does not have WHEN clicking it THEN does not navigate`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sendEvent(BookDetailsUiEvent.OnChapterClick(chapterNumber = 51))

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN the details screen WHEN going back THEN navigates back`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sendEvent(BookDetailsUiEvent.OnBackClick)

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertEquals(AnalyticsEventNames.BOOK_DETAILS_BACK_CLICKED to emptyMap(), trackedEvents.single())
    }

    private fun successState(): BookDetailsUiState.Success =
        assertIs<BookDetailsUiState.Success>(viewModel.uiState.value)

    private fun chapter(
        number: Int,
        isRead: Boolean,
    ): BookChapterModel = BookChapterModel(
        number = number,
        verses = emptyList(),
        isRead = isRead,
        readUpdatedAt = null,
    )

    private suspend fun seedGenesisChapters() {
        database.bookDao().insertBook(
            BookEntity(
                id = "GEN",
                favoriteUpdatedAt = null,
                isFavoritePendingSync = false,
                isRead = false,
                isFavorite = false,
            ),
        )
        database.chapterDao().insertChapters(
            repository.books.value
                .firstOrNull()
                ?.chapters
                .orEmpty()
                .map { chapter ->
                    ChapterEntity(
                        number = chapter.number,
                        bookId = "GEN",
                        isRead = chapter.isRead,
                        id = 0,
                        readUpdatedAt = null,
                        isReadPendingSync = false,
                    )
                },
        )
    }

    private fun TestScope.sendEvent(event: BookDetailsUiEvent) {
        viewModel.onEvent(event)
        runCurrent()
    }

    private suspend fun TestScope.prepareScenario(book: BookDataModel? = genesis) {
        val navigator = Navigator()
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = recordedEvents
        reviewTriggers = MutableStateFlow(emptyList())
        loginNudgeRequests = MutableStateFlow(0)
        repository = FakeBooksRepository(listOfNotNull(book))
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        viewModel = BookDetailsViewModel(
            booksRepository = repository,
            markBookRead = UpdateBookReadStatusUseCase(
                bookDao = database.bookDao(),
                chapterDao = database.chapterDao(),
                verseDao = database.verseDao(),
                currentTimestampProvider = { TIMESTAMP },
                trackEvent = { _, _ -> },
            ),
            requestLoginNudgeIfNeeded = { loginNudgeRequests.value++ },
            navigator = navigator,
            platform = Platform.Android,
            route = BookDetailsNavRoute(BookId.GEN.name),
            bookGroupMapper = BookGroupMapper(),
            requestReviewIfNeeded = { trigger -> reviewTriggers.value += trigger },
            trackEvent = { name, params -> recordedEvents += name to params },
            getBookByIdFlow = GetBookByIdFlowUseCase(repository),
        )
        runCurrent()
        if (book != null) {
            viewModel.uiState.first { it is BookDetailsUiState.Success }
        }
    }

    private companion object {
        const val TIMESTAMP = 1_000L
    }
}

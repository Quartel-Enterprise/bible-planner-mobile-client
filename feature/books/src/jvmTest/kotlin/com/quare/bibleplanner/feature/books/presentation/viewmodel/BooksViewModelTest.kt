package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.usecase.ObserveBooksScreenPreferencesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ToggleBookFavoriteUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.books.presentation.mapper.BookCategorizationMapper
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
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
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class BooksViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val almostSearchDebounce = 999.milliseconds
    private lateinit var viewModel: BooksViewModel
    private lateinit var repository: FakeBooksRepository
    private lateinit var actions: List<BooksUiAction>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>
    private var loginNudgeRequests = 0
    private val appLanguage = MutableStateFlow(Language.ENGLISH)

    private val genesis = BookDataModel(
        id = BookId.GEN,
        chapters = listOf(chapter(isRead = true), chapter(isRead = true)),
        isRead = true,
        isFavorite = false,
    )
    private val exodus = BookDataModel(
        id = BookId.EXO,
        chapters = listOf(chapter(isRead = true), chapter(isRead = false)),
        isRead = false,
        isFavorite = false,
    )
    private val matthew = BookDataModel(
        id = BookId.MAT,
        chapters = listOf(chapter(isRead = false)),
        isRead = false,
        isFavorite = true,
    )
    private val john = BookDataModel(
        id = BookId.JHN,
        chapters = emptyList(),
        isRead = false,
        isFavorite = false,
    )

    private val defaultLocale: Locale = Locale.getDefault()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        Locale.setDefault(Locale.US)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun `GIVEN a persisted old testament WHEN opening THEN lists its books in a list`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

        // When
        val state = successState()

        // Then
        assertEquals(BookTestamentFilter.OldTestament, state.selectedTestamentFilter)
        assertEquals(BookLayoutFormat.List, state.layoutFormat)
        assertTrue(state.shouldShowTestamentToggle)
        assertEquals(
            listOf(
                BookPresentationModel(
                    id = BookId.GEN,
                    name = "Genesis",
                    chapterProgressText = "2 / 2",
                    progress = 1f,
                    percentageText = "100%",
                    isCompleted = true,
                    isFavorite = false,
                ),
                BookPresentationModel(
                    id = BookId.EXO,
                    name = "Exodus",
                    chapterProgressText = "1 / 2",
                    progress = 0.5f,
                    percentageText = "50%",
                    isCompleted = false,
                    isFavorite = false,
                ),
            ),
            state.filteredBooks,
        )
        assertEquals(listOf(BookGroup.Pentateuch), state.visibleGroups.map { it.group })
    }

    @Test
    fun `GIVEN the book names still loading WHEN the books change twice THEN reads the names once`() =
        runTest(testDispatcher) {
            // Given
            val names = CompletableDeferred<Map<BookId, String>>()
            var nameReads = 0
            createViewModel(
                loadBookNames = {
                    nameReads++
                    names.await()
                },
            )
            runCurrent()

            // When
            repository.books.value = listOf(genesis)
            runCurrent()
            repository.books.value = listOf(genesis, exodus)
            runCurrent()
            names.complete(mapOf(BookId.GEN to "Genesis", BookId.EXO to "Exodus"))
            advanceUntilIdle()

            // Then
            assertEquals(1, nameReads)
            assertEquals(listOf("Genesis", "Exodus"), successState().filteredBooks.map { it.name })
        }

    @Test
    fun `GIVEN a book without chapters WHEN opening THEN shows it with no progress`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = successState()

        // Then
        val johnModel = state.books.single { it.id == BookId.JHN }
        assertEquals(0f, johnModel.progress)
        assertEquals("0 / 0", johnModel.chapterProgressText)
        assertFalse(johnModel.isCompleted)
    }

    @Test
    fun `GIVEN a persisted grid layout and new testament WHEN opening THEN restores them`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            layoutFormat = BookLayoutFormat.Grid.name,
            selectedTestament = BookTestamentFilter.NewTestament.name,
        )

        // When
        val state = successState()

        // Then
        assertEquals(BookLayoutFormat.Grid, state.layoutFormat)
        assertEquals(BookTestamentFilter.NewTestament, state.selectedTestamentFilter)
        assertEquals(listOf(BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
    }

    @Test
    fun `GIVEN unknown persisted preferences WHEN opening THEN falls back to the defaults`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            layoutFormat = "Carousel",
            selectedTestament = "ApocryphalTestament",
        )

        // When
        val state = successState()

        // Then
        assertEquals(BookLayoutFormat.List, state.layoutFormat)
        assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
    }

    @Test
    fun `GIVEN the books change WHEN they are emitted again THEN refreshes the list keeping the names`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            repository.books.value = listOf(genesis.copy(isFavorite = true), exodus, matthew, john)
            runCurrent()

            // Then
            val genesisModel = successState().books.first { it.id == BookId.GEN }
            assertTrue(genesisModel.isFavorite)
            assertEquals("Genesis", genesisModel.name)
        }

    @Test
    fun `GIVEN a search query WHEN typing THEN searches both testaments and scrolls to the top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("MATT"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.MAT), state.filteredBooks.map { it.id })
            assertFalse(state.shouldShowTestamentToggle)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
        }

    @Test
    fun `GIVEN a search query WHEN the typing settles THEN tracks the search once with the last query length`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("ge"))

            // When
            advanceTimeBy(almostSearchDebounce)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen"))
            advanceUntilIdle()

            // Then
            assertEquals(
                listOf(AnalyticsEventNames.BOOKS_SEARCH_USED to mapOf<String, Any>(AnalyticsParams.QUERY_LENGTH to 3)),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a blank search query WHEN typing THEN does not track a search`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sendEvent(BooksUiEvent.OnSearchQueryChange("  "))
        advanceUntilIdle()

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an active search WHEN clearing it THEN shows the testament books again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnSearchQueryChange("zzz"))

        // When
        sendEvent(BooksUiEvent.OnClearSearch)

        // Then
        val state = successState()
        assertEquals("", state.searchQuery)
        assertTrue(state.shouldShowTestamentToggle)
        assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
    }

    @Test
    fun `GIVEN all testaments WHEN selecting the new testament THEN persists it and tracks the switch`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.NewTestament))

            // Then
            assertEquals(BookTestamentFilter.NewTestament, successState().selectedTestamentFilter)
            assertEquals(listOf(BookTestamentFilter.NewTestament.name), repository.selectedTestaments)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
            assertEquals(
                AnalyticsEventNames.TESTAMENT_SWITCHED to mapOf<String, Any>(AnalyticsParams.TESTAMENT to "new"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a book WHEN clicking it THEN opens its details`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val book = successState().filteredBooks.first()

        // When
        sendEvent(BooksUiEvent.OnBookClick(book))

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.Navigate(BookDetailsNavRoute("GEN"))), commands)
        assertEquals(
            AnalyticsEventNames.BOOK_CLICKED to mapOf<String, Any>(AnalyticsParams.BOOK_ID to "gen"),
            trackedEvents.single(),
        )
    }

    @Test
    fun `GIVEN no filter WHEN toggling only read THEN shows the completed books of every testament`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleFilterMenu)

            // When
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertFalse(state.isFilterMenuVisible)
            assertEquals(
                listOf(BookFilterType.OnlyRead),
                state.filterOptions.filter { it.isSelected }.map { it.type },
            )
            assertEquals(
                AnalyticsEventNames.BOOKS_FILTER_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.FILTER_TYPE to "only_read",
                    AnalyticsParams.IS_ACTIVE to true,
                ),
                trackedEvents.last(),
            )
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
        }

    @Test
    fun `GIVEN only read active WHEN toggling only unread THEN replaces it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

        // Then
        val state = successState()
        assertEquals(listOf(BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
        assertEquals(
            listOf(BookFilterType.OnlyUnread),
            state.filterOptions.filter { it.isSelected }.map { it.type },
        )
    }

    @Test
    fun `GIVEN only unread active WHEN toggling only read THEN replaces it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

        // Then
        assertEquals(listOf(BookId.GEN), successState().filteredBooks.map { it.id })
    }

    @Test
    fun `GIVEN a filter active WHEN toggling it again THEN removes it and tracks it as inactive`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

            // When
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

            // Then
            val state = successState()
            assertTrue(state.filterOptions.none { it.isSelected })
            assertTrue(state.shouldShowTestamentToggle)
            assertEquals(
                AnalyticsEventNames.BOOKS_FILTER_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.FILTER_TYPE to "only_unread",
                    AnalyticsParams.IS_ACTIVE to false,
                ),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN only read active WHEN toggling only read again THEN removes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

        // Then
        assertTrue(successState().filterOptions.none { it.isSelected })
    }

    @Test
    fun `GIVEN only unread active WHEN toggling favorites THEN combines both filters`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

        // Then
        assertEquals(listOf(BookId.MAT), successState().filteredBooks.map { it.id })
        assertEquals(
            AnalyticsEventNames.BOOKS_FILTER_TOGGLED to mapOf<String, Any>(
                AnalyticsParams.FILTER_TYPE to "favorites",
                AnalyticsParams.IS_ACTIVE to true,
            ),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN favorites active WHEN toggling favorites again THEN removes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

        // Then
        assertTrue(successState().filterOptions.none { it.isSelected })
    }

    @Test
    fun `GIVEN a favorite book WHEN toggling its favorite THEN unfavorites it and requests the login nudge`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnToggleFavorite(BookId.MAT))

            // Then
            assertEquals(listOf(BookId.MAT to false), repository.favoriteUpdates)
            assertEquals(1, loginNudgeRequests)
            assertEquals(
                AnalyticsEventNames.BOOK_FAVORITE_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "mat",
                    AnalyticsParams.IS_FAVORITE to false,
                    AnalyticsParams.SOURCE to "books_list",
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a book that is not listed WHEN toggling its favorite THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sendEvent(BooksUiEvent.OnToggleFavorite(BookId.REV))

        // Then
        assertTrue(repository.favoriteUpdates.isEmpty())
        assertEquals(0, loginNudgeRequests)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a closed filter menu WHEN toggling and then dismissing it THEN opens and closes it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleFilterMenu)
            val openedState = successState()

            // When
            sendEvent(BooksUiEvent.OnDismissFilterMenu)

            // Then
            assertTrue(openedState.isFilterMenuVisible)
            assertFalse(successState().isFilterMenuVisible)
        }

    @Test
    fun `GIVEN a closed sort menu WHEN toggling and then dismissing it THEN opens and closes it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleSortMenu)
            val openedState = successState()

            // When
            sendEvent(BooksUiEvent.OnDismissSortMenu)

            // Then
            assertTrue(openedState.isSortMenuVisible)
            assertFalse(successState().isSortMenuVisible)
        }

    @Test
    fun `GIVEN no sort WHEN sorting ascending THEN sorts every book by name and tracks it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleSortMenu)

        // When
        sendEvent(BooksUiEvent.OnSortOrderSelect(BookSortOrder.AlphabeticalAscending))

        // Then
        val state = successState()
        assertEquals(listOf(BookId.EXO, BookId.GEN, BookId.JHN, BookId.MAT), state.filteredBooks.map { it.id })
        assertEquals(BookSortOrder.AlphabeticalAscending, state.sortOrder)
        assertFalse(state.isSortMenuVisible)
        assertFalse(state.shouldShowTestamentToggle)
        assertEquals(
            AnalyticsEventNames.BOOKS_SORT_CHANGED to
                mapOf<String, Any>(AnalyticsParams.SORT_ORDER to "alphabetical_ascending"),
            trackedEvents.last(),
        )
        assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
    }

    @Test
    fun `GIVEN no sort WHEN sorting descending THEN sorts every group by name descending`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

        // When
        sendEvent(BooksUiEvent.OnSortOrderSelect(BookSortOrder.AlphabeticalDescending))

        // Then
        val state = successState()
        assertEquals(listOf(BookId.MAT, BookId.JHN, BookId.GEN, BookId.EXO), state.filteredBooks.map { it.id })
        assertEquals(
            listOf(BookId.GEN, BookId.EXO),
            state.visibleGroups
                .single()
                .books
                .map { it.id },
        )
        assertEquals(
            AnalyticsEventNames.BOOKS_SORT_CHANGED to
                mapOf<String, Any>(AnalyticsParams.SORT_ORDER to "alphabetical_descending"),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN an ascending sort WHEN sorting ascending again THEN clears the sort without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)
            sendEvent(BooksUiEvent.OnSortOrderSelect(BookSortOrder.AlphabeticalAscending))

            // When
            sendEvent(BooksUiEvent.OnSortOrderSelect(BookSortOrder.AlphabeticalAscending))

            // Then
            val state = successState()
            assertEquals(null, state.sortOrder)
            assertEquals(listOf(BookId.GEN, BookId.EXO), state.filteredBooks.map { it.id })
            assertEquals(1, trackedEvents.count { it.first == AnalyticsEventNames.BOOKS_SORT_CHANGED })
        }

    @Test
    fun `GIVEN the list layout WHEN selecting the grid layout THEN persists it and scrolls to the top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnLayoutFormatSelect(BookLayoutFormat.Grid))

            // Then
            assertEquals(BookLayoutFormat.Grid, successState().layoutFormat)
            assertEquals(listOf(BookLayoutFormat.Grid.name), repository.layoutFormats)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
        }

    @Test
    fun `GIVEN no persisted testament WHEN opening THEN lists every book grouped old testament first`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val state = successState()

            // Then
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertTrue(state.shouldShowTestamentToggle)
            assertFalse(state.isTestamentMenuVisible)
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
            assertEquals(
                listOf(
                    BookGroup.Pentateuch to listOf(BookId.GEN, BookId.EXO),
                    BookGroup.Gospels to listOf(BookId.MAT, BookId.JHN),
                ),
                state.visibleGroups.map { group -> group.group to group.books.map { it.id } },
            )
        }

    @Test
    fun `GIVEN all testaments WHEN new testament books are emitted first THEN groups the old testament first`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            repository.books.value = listOf(matthew, john, genesis, exodus)
            runCurrent()

            // Then
            assertEquals(
                listOf(BookGroup.Pentateuch, BookGroup.Gospels),
                successState().visibleGroups.map { it.group },
            )
        }

    @Test
    fun `GIVEN a persisted all testaments WHEN opening THEN restores it and lists every book`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.All.name)

            // When
            val state = successState()

            // Then
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
        }

    @Test
    fun `GIVEN the old testament selected WHEN all testaments is persisted THEN restores all testaments`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

            // When
            repository.selectedTestament.value = BookTestamentFilter.All.name
            runCurrent()

            // Then
            val state = successState()
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertEquals(listOf(BookGroup.Pentateuch, BookGroup.Gospels), state.visibleGroups.map { it.group })
        }

    @Test
    fun `GIVEN a closed testament menu WHEN toggling it THEN opens it and tracks the opening`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnToggleTestamentMenu)

            // Then
            assertTrue(successState().isTestamentMenuVisible)
            assertEquals(
                AnalyticsEventNames.BOOKS_TESTAMENT_MENU_OPENED to emptyMap<String, Any>(),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN an open testament menu WHEN toggling it again THEN closes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleTestamentMenu)

        // When
        sendEvent(BooksUiEvent.OnToggleTestamentMenu)

        // Then
        assertFalse(successState().isTestamentMenuVisible)
    }

    @Test
    fun `GIVEN an open testament menu WHEN dismissing it THEN closes it and tracks the dismissal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleTestamentMenu)

            // When
            sendEvent(BooksUiEvent.OnDismissTestamentMenu)

            // Then
            val state = successState()
            assertFalse(state.isTestamentMenuVisible)
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertTrue(repository.selectedTestaments.isEmpty())
            assertEquals(
                AnalyticsEventNames.BOOKS_TESTAMENT_MENU_DISMISSED to emptyMap<String, Any>(),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN an open testament menu WHEN selecting a testament THEN closes the menu`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleTestamentMenu)

        // When
        sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.OldTestament))

        // Then
        val state = successState()
        assertFalse(state.isTestamentMenuVisible)
        assertEquals(BookTestamentFilter.OldTestament, state.selectedTestamentFilter)
    }

    @Test
    fun `GIVEN an open testament menu WHEN selecting the current testament THEN only closes the menu`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleTestamentMenu)

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.All))

            // Then
            val state = successState()
            assertFalse(state.isTestamentMenuVisible)
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertTrue(repository.selectedTestaments.isEmpty())
            assertTrue(actions.isEmpty())
            assertEquals(
                listOf(AnalyticsEventNames.BOOKS_TESTAMENT_MENU_OPENED),
                trackedEvents.map { it.first },
            )
        }

    @Test
    fun `GIVEN all testaments WHEN selecting the old testament THEN lists only its books and tracks old`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.OldTestament))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN, BookId.EXO), state.filteredBooks.map { it.id })
            assertEquals(listOf(BookGroup.Pentateuch), state.visibleGroups.map { it.group })
            assertEquals(listOf(BookTestamentFilter.OldTestament.name), repository.selectedTestaments)
            assertEquals(
                AnalyticsEventNames.TESTAMENT_SWITCHED to mapOf<String, Any>(AnalyticsParams.TESTAMENT to "old"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the new testament WHEN selecting all testaments THEN lists every book persists it and tracks all`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.NewTestament.name)

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.All))

            // Then
            val state = successState()
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
            assertEquals(listOf(BookGroup.Pentateuch, BookGroup.Gospels), state.visibleGroups.map { it.group })
            assertEquals(listOf(BookTestamentFilter.All.name), repository.selectedTestaments)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
            assertEquals(
                AnalyticsEventNames.TESTAMENT_SWITCHED to mapOf<String, Any>(AnalyticsParams.TESTAMENT to "all"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the old testament WHEN searching a new testament book THEN finds it and hides the testament chip`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("MATT"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.MAT), state.filteredBooks.map { it.id })
            assertFalse(state.shouldShowTestamentToggle)
        }

    @Test
    fun `GIVEN the new testament WHEN toggling the only read filter THEN shows the completed old testament books`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.NewTestament.name)

            // When
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertFalse(state.shouldShowTestamentToggle)
        }

    @Test
    fun `GIVEN loaded books WHEN a native UI watches the state THEN receives the current state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val states = mutableListOf<BooksUiState>()

            // When
            viewModel.stateWatcher.observe { states += it }

            // Then
            assertEquals(listOf(viewModel.uiState.value), states)
            assertIs<BooksUiState.Success>(states.single())
        }

    @Test
    fun `GIVEN a native UI watches the state WHEN selecting a testament THEN receives the updated state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val states = mutableListOf<BooksUiState>()
            viewModel.stateWatcher.observe { states += it }

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.NewTestament))

            // Then
            assertEquals(
                BookTestamentFilter.NewTestament,
                assertIs<BooksUiState.Success>(states.last()).selectedTestamentFilter,
            )
        }

    @Test
    fun `GIVEN a native UI watches the actions WHEN selecting a testament THEN receives the scroll to top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val watchedActions = mutableListOf<BooksUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.NewTestament))

            // Then
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), watchedActions)
        }

    @Test
    fun `GIVEN the books in English WHEN the app language changes THEN renames and searches in the new language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            Locale.setDefault(Locale.forLanguageTag("pt-BR"))

            // When
            appLanguage.value = Language.PORTUGUESE_BRAZIL
            // Why: the names load from the resources off the test dispatcher, so this waits for the renamed state.
            viewModel.uiState.first { state ->
                (state as? BooksUiState.Success)?.books?.any { it.name == PORTUGUESE_GENESIS } == true
            }
            sendEvent(BooksUiEvent.OnSearchQueryChange("gênesis"))

            // Then
            val state = successState()
            assertEquals(PORTUGUESE_GENESIS, state.books.first { it.id == BookId.GEN }.name)
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
        }

    private fun successState(): BooksUiState.Success = assertIs<BooksUiState.Success>(viewModel.uiState.value)

    private fun chapter(isRead: Boolean): BookChapterModel = BookChapterModel(
        number = 1,
        verses = emptyList(),
        isRead = isRead,
        readUpdatedAt = null,
    )

    private fun TestScope.sendEvent(event: BooksUiEvent) {
        viewModel.onEvent(event)
        runCurrent()
    }

    private fun TestScope.createViewModel(
        layoutFormat: String? = null,
        selectedTestament: String? = null,
        loadBookNames: LoadBookNames = LoadBookNames { getBookNames() },
    ) {
        val navigator = Navigator()
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = recordedEvents
        loginNudgeRequests = 0
        repository = FakeBooksRepository(listOf(genesis, exodus, matthew, john))
        repository.layoutFormat.value = layoutFormat
        repository.selectedTestament.value = selectedTestament
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        val bookGroupMapper = BookGroupMapper()
        viewModel = BooksViewModel(
            booksRepository = repository,
            toggleBookFavorite = ToggleBookFavoriteUseCase(repository),
            bookGroupMapper = bookGroupMapper,
            bookCategorizationMapper = BookCategorizationMapper(bookGroupMapper),
            requestLoginNudgeIfNeeded = { loginNudgeRequests++ },
            navigator = navigator,
            loadBookNames = loadBookNames,
            trackEvent = { name, params -> recordedEvents += name to params },
            observeBooksScreenPreferences = ObserveBooksScreenPreferencesUseCase(repository),
            getAppLanguageFlow = GetAppLanguageFlow { appLanguage },
        )
    }

    private suspend fun TestScope.prepareScenario(
        layoutFormat: String? = null,
        selectedTestament: String? = null,
    ) {
        createViewModel(
            layoutFormat = layoutFormat,
            selectedTestament = selectedTestament,
        )
        viewModel.uiState.first { it is BooksUiState.Success }
        actions = mutableListOf<BooksUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
        runCurrent()
    }

    private companion object {
        const val PORTUGUESE_GENESIS = "Gênesis"
    }
}

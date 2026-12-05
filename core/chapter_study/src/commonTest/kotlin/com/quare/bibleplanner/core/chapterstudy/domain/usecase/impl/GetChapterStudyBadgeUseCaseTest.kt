package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyStatusModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.domain.store.ChapterStudyStatusPrefetchStore
import com.quare.bibleplanner.core.chapterstudy.testing.ChapterStudyRequest
import com.quare.bibleplanner.core.chapterstudy.testing.FakeChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.chapterstudy.testing.FakeChapterStudyRepository
import com.quare.bibleplanner.core.chapterstudy.testing.createChapterStudy
import com.quare.bibleplanner.core.daystudy.domain.mapper.LanguageCodeMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class GetChapterStudyBadgeUseCaseTest {
    private val target = ChapterStudyTargetModel(
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private val scopeRequest = ChapterStudyRequest(
        chapter = ChapterRef(
            bibleVersionId = "ACF",
            bookId = BookId.GEN,
            chapterNumber = 3,
        ),
        languageCode = "pt-BR",
    )
    private val statusKey = ChapterStudyStatusKey(
        userId = "user-1",
        scope = ChapterStudyScope(
            chapter = scopeRequest.chapter,
            languageCode = scopeRequest.languageCode,
        ),
    )
    private val status = ChapterStudyStatusModel(
        freeLimit = 3,
        usedCount = 1,
        isUnlocked = false,
        cacheToken = "token",
        rewardedRemainingToday = 2,
    )
    private lateinit var useCase: GetChapterStudyBadgeUseCase
    private lateinit var repository: FakeChapterStudyRepository
    private lateinit var coordinator: FakeChapterStudyGenerationCoordinator
    private var userIdReads = 0
    private var isProReads = 0

    @Test
    fun `GIVEN a free user with the study cached WHEN getting the badge THEN it is Generated`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = createChapterStudy(),
            userId = "user-1",
            isPro = false,
            storedStatuses = emptyMap(),
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Generated,
            actual = badge,
        )
        assertEquals(
            expected = listOf(scopeRequest),
            actual = repository.cacheLookups,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a logged out user with the study cached WHEN getting the badge THEN it is Generated`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = createChapterStudy(),
            userId = null,
            isPro = false,
            storedStatuses = emptyMap(),
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Generated,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN the study cached WHEN getting the badge THEN reads neither the user nor the plan nor the quota`() =
        runTest {
            // Given
            prepareScenario(
                cachedStudy = createChapterStudy(),
                userId = "user-1",
                isPro = true,
                storedStatuses = mapOf(statusKey to status),
            )

            // When
            useCase(target)

            // Then
            assertEquals(
                expected = 0,
                actual = userIdReads,
            )
            assertEquals(
                expected = 0,
                actual = isProReads,
            )
            assertTrue(coordinator.generatingCountExclusions.isEmpty())
            assertTrue(repository.statusRequests.isEmpty())
        }

    @Test
    fun `GIVEN a logged out user without the study WHEN getting the badge THEN there is none`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = null,
            isPro = false,
            storedStatuses = mapOf(statusKey to status),
        )

        // When
        val badge = useCase(target)

        // Then
        assertNull(badge)
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a Pro user without a prefetched status WHEN getting the badge THEN it is Pro`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = true,
            storedStatuses = emptyMap(),
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Pro,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a Pro user with free studies left in the status WHEN getting the badge THEN it is Pro`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = true,
            storedStatuses = mapOf(statusKey to status),
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Pro,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a free user without a prefetched status WHEN getting the badge THEN there is none`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = emptyMap(),
        )

        // When
        val badge = useCase(target)

        // Then
        assertNull(badge)
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a free user with the chapter unlocked WHEN getting the badge THEN it is Generated`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(statusKey to status.copy(isUnlocked = true)),
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Generated,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN the chapter unlocked and the quota spent WHEN getting the badge THEN it is Generated`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(
                statusKey to status.copy(
                    usedCount = 3,
                    isUnlocked = true,
                ),
            ),
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Generated,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a free user with free studies left WHEN getting the badge THEN it is Free with what is left`() =
        runTest {
            // Given
            prepareScenario(
                cachedStudy = null,
                userId = "user-1",
                isPro = false,
                storedStatuses = mapOf(statusKey to status),
            )

            // When
            val badge = useCase(target)

            // Then
            assertEquals(
                expected = ChapterStudyBadgeModel.Free(remaining = 2),
                actual = badge,
            )
            assertTrue(repository.statusRequests.isEmpty())
        }

    @Test
    fun `GIVEN a study generating for another chapter WHEN getting the badge THEN it counts as spent`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(statusKey to status),
            generatingElsewhereCount = 1,
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Free(remaining = 1),
            actual = badge,
        )
        assertEquals(
            expected = listOf(target),
            actual = coordinator.generatingCountExclusions,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a free user who used the whole limit WHEN getting the badge THEN it is Pro`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(statusKey to status.copy(usedCount = 3)),
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Pro,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a free user who used more than the limit WHEN getting the badge THEN it is Pro`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(statusKey to status.copy(usedCount = 5)),
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Pro,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN studies generating elsewhere take what is left WHEN getting the badge THEN it is Pro`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(statusKey to status),
            generatingElsewhereCount = 2,
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Pro,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN studies generating elsewhere exceed what is left WHEN getting the badge THEN it is Pro`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(statusKey to status),
            generatingElsewhereCount = 4,
        )

        // When
        val badge = useCase(target)

        // Then
        assertEquals(
            expected = ChapterStudyBadgeModel.Pro,
            actual = badge,
        )
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a status prefetched for another user WHEN getting the badge THEN there is none`() = runTest {
        // Given
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(statusKey.copy(userId = "user-2") to status),
        )

        // When
        val badge = useCase(target)

        // Then
        assertNull(badge)
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a status prefetched for another chapter WHEN getting the badge THEN there is none`() = runTest {
        // Given
        val otherChapterKey = statusKey.copy(
            scope = statusKey.scope.copy(
                chapter = scopeRequest.chapter.copy(chapterNumber = 4),
            ),
        )
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(otherChapterKey to status),
        )

        // When
        val badge = useCase(target)

        // Then
        assertNull(badge)
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a status prefetched for another Bible version WHEN getting the badge THEN there is none`() = runTest {
        // Given
        val otherVersionKey = statusKey.copy(
            scope = statusKey.scope.copy(
                chapter = scopeRequest.chapter.copy(bibleVersionId = "NVI"),
            ),
        )
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(otherVersionKey to status),
        )

        // When
        val badge = useCase(target)

        // Then
        assertNull(badge)
        assertTrue(repository.statusRequests.isEmpty())
    }

    @Test
    fun `GIVEN a status prefetched for another language WHEN getting the badge THEN there is none`() = runTest {
        // Given
        val otherLanguageKey = statusKey.copy(
            scope = statusKey.scope.copy(languageCode = "en"),
        )
        prepareScenario(
            cachedStudy = null,
            userId = "user-1",
            isPro = false,
            storedStatuses = mapOf(otherLanguageKey to status),
        )

        // When
        val badge = useCase(target)

        // Then
        assertNull(badge)
        assertTrue(repository.statusRequests.isEmpty())
    }

    private suspend fun prepareScenario(
        cachedStudy: ChapterStudyModel?,
        userId: String?,
        isPro: Boolean,
        storedStatuses: Map<ChapterStudyStatusKey, ChapterStudyStatusModel>,
        generatingElsewhereCount: Int = 0,
    ) {
        repository = FakeChapterStudyRepository(
            cachedStudy = cachedStudy,
            status = null,
            events = emptyList(),
        )
        coordinator = FakeChapterStudyGenerationCoordinator().apply {
            generatingCount = generatingElsewhereCount
        }
        val store = ChapterStudyStatusPrefetchStore()
        storedStatuses.forEach { (key, storedStatus) ->
            store.fetchAndKeep(key) { storedStatus }
        }
        useCase = GetChapterStudyBadgeUseCase(
            repository = repository,
            scopeResolver = ChapterStudyScopeResolver(
                bibleRepository = FakeBibleRepository(
                    bibles = emptyList(),
                    selectedVersionId = "ACF",
                ),
                getAppLanguageFlow = { flowOf(Language.PORTUGUESE_BRAZIL) },
                languageCodeMapper = LanguageCodeMapper(),
            ),
            generationCoordinator = coordinator,
            statusPrefetchStore = store,
            observeAuthenticatedUserId = {
                userIdReads++
                flowOf(userId)
            },
            observeIsProUser = {
                isProReads++
                flowOf(isPro)
            },
        )
    }
}

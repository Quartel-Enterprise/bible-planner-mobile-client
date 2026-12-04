package com.quare.bibleplanner.feature.releasenotes.data.repository

import com.quare.bibleplanner.core.date.toDateRepresentation
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesReleaseEntity
import com.quare.bibleplanner.core.provider.room.relation.ReleaseNotesReleaseWithNotes
import com.quare.bibleplanner.core.provider.room.testing.FakeReleaseNotesDao
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.releasenotes.data.mapper.ReleaseNotesLanguageMapper
import com.quare.bibleplanner.feature.releasenotes.data.mapper.SavedReleaseNotesMapper
import com.quare.bibleplanner.feature.releasenotes.data.parser.ReleaseNotesFeedParser
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReleaseNotesRepositoryImplTest {
    private val feedDate = LocalDate(
        year = 2024,
        month = 3,
        day = 10,
    )
    private val savedEnglishFeed = listOf(
        savedRelease(
            id = 1,
            language = "en",
            feedLanguage = "en",
            version = "0.0.2",
            text = "Saved english note",
        ),
    )
    private val savedPortugueseFeed = listOf(
        savedRelease(
            id = 2,
            language = "pt",
            feedLanguage = "pt",
            version = "0.0.2",
            text = "Nota salva",
        ),
    )

    private lateinit var repository: ReleaseNotesRepositoryImpl
    private lateinit var dao: FakeReleaseNotesDao
    private lateinit var requestedFeeds: List<String>
    private lateinit var bundledLanguages: List<String>

    @Test
    fun `GIVEN nothing saved WHEN observing THEN shows the bundled notes of the app language without the network`() =
        runTest {
            // Given
            prepareScenario(
                language = Language.PORTUGUESE_BRAZIL,
                fetchFeed = { awaitCancellation() },
            )

            // When
            val notes = repository.observeReleaseNotes().first()

            // Then
            assertEquals(listOf(bundledNote(language = "pt")), notes)
            assertEquals(listOf("pt"), bundledLanguages)
            assertEquals(emptyList(), requestedFeeds)
        }

    @Test
    fun `GIVEN a saved feed WHEN observing THEN shows the saved notes without the network`() = runTest {
        // Given
        prepareScenario(
            saved = savedEnglishFeed,
            fetchFeed = { awaitCancellation() },
        )

        // When
        val notes = repository.observeReleaseNotes().first()

        // Then
        assertEquals(
            listOf(
                ReleaseNoteModel(
                    version = "0.0.2",
                    changes = listOf("Saved english note"),
                    dateRepresentation = feedDate.toDateRepresentation(),
                ),
            ),
            notes,
        )
        assertEquals(emptyList(), requestedFeeds)
    }

    @Test
    fun `GIVEN a feed saved only for another language WHEN observing THEN shows the bundled notes`() = runTest {
        // Given
        prepareScenario(
            language = Language.SPANISH,
            saved = savedEnglishFeed + savedPortugueseFeed,
        )

        // When
        val notes = repository.observeReleaseNotes().first()

        // Then
        assertEquals(listOf(bundledNote(language = "es")), notes)
    }

    @Test
    fun `GIVEN the bundled notes on screen WHEN a fresh feed arrives THEN the notes become the ones of the feed`() =
        runTest {
            // Given
            prepareScenario(
                fetchFeed = feeds("en" to freshFeed("Fresh note")),
            )
            val observed = mutableListOf<List<ReleaseNoteModel>>()
            backgroundScope.launch { repository.observeReleaseNotes().collect { observed += it } }
            runCurrent()

            // When
            repository.refreshReleaseNotes()
            runCurrent()

            // Then
            assertEquals(listOf(bundledNote(language = "en")), observed.first())
            assertEquals(
                listOf(
                    ReleaseNoteModel(
                        version = "0.0.3",
                        changes = listOf("Fresh note"),
                        dateRepresentation = feedDate.toDateRepresentation(),
                    ),
                ),
                observed.last(),
            )
        }

    @Test
    fun `GIVEN a saved feed WHEN a fresh feed arrives THEN it replaces the saved one`() = runTest {
        // Given
        prepareScenario(
            saved = savedEnglishFeed,
            fetchFeed = feeds("en" to freshFeed("Fresh note")),
        )

        // When
        val result = repository.refreshReleaseNotes()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            listOf("0.0.3" to listOf("Fresh note")),
            repository.observeReleaseNotes().first().map { note -> note.version to note.changes },
        )
    }

    @Test
    fun `GIVEN a fresh feed WHEN refreshing THEN leaves the feed saved for another language alone`() = runTest {
        // Given
        prepareScenario(
            saved = savedEnglishFeed + savedPortugueseFeed,
            fetchFeed = feeds("en" to freshFeed("Fresh note")),
        )

        // When
        repository.refreshReleaseNotes()

        // Then
        assertEquals(
            listOf("pt" to "0.0.2", "en" to "0.0.3"),
            savedVersions(),
        )
    }

    @Test
    fun `GIVEN a saved feed and the site answers its HTML page WHEN refreshing THEN keeps the saved feed`() = runTest {
        // Given
        prepareScenario(
            saved = savedEnglishFeed,
            fetchFeed = feeds("en" to HTML_PAGE),
        )

        // When
        val result = repository.refreshReleaseNotes()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(savedEnglishFeed, dao.releases.value)
    }

    @Test
    fun `GIVEN a saved feed and the site answers not found WHEN refreshing THEN keeps the saved feed`() = runTest {
        // Given
        prepareScenario(
            saved = savedEnglishFeed,
            fetchFeed = feeds(),
        )

        // When
        val result = repository.refreshReleaseNotes()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(savedEnglishFeed, dao.releases.value)
    }

    @Test
    fun `GIVEN a saved feed and the device is offline WHEN refreshing THEN fails and keeps the saved feed`() = runTest {
        // Given
        prepareScenario(
            saved = savedEnglishFeed,
            fetchFeed = { throw IllegalStateException("offline") },
        )

        // When
        val result = repository.refreshReleaseNotes()

        // Then
        val error = assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals("offline", error.message)
        assertEquals(savedEnglishFeed, dao.releases.value)
    }

    @Test
    fun `GIVEN a saved feed and a truncated answer WHEN refreshing THEN keeps the saved feed`() = runTest {
        // Given
        prepareScenario(
            saved = savedEnglishFeed,
            fetchFeed = feeds("en" to freshFeed("Fresh note").dropLast(12)),
        )

        // When
        val result = repository.refreshReleaseNotes()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(savedEnglishFeed, dao.releases.value)
    }

    @Test
    fun `GIVEN a saved feed and an answer that is not a releases object WHEN refreshing THEN keeps the saved feed`() =
        runTest {
            // Given
            prepareScenario(
                saved = savedEnglishFeed,
                fetchFeed = feeds("en" to """[{"version":"0.0.3","notes":[{"text":"Fresh","platforms":["all"]}]}]"""),
            )

            // When
            val result = repository.refreshReleaseNotes()

            // Then
            assertTrue(result.isSuccess)
            assertEquals(savedEnglishFeed, dao.releases.value)
        }

    @Test
    fun `GIVEN a saved feed and a feed with no readable release WHEN refreshing THEN keeps the saved feed`() = runTest {
        // Given
        prepareScenario(
            saved = savedEnglishFeed,
            fetchFeed = feeds("en" to """{"releases":[{"beta":false},"0.0.3",{"version":"0.0.3"}]}"""),
        )

        // When
        val result = repository.refreshReleaseNotes()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(savedEnglishFeed, dao.releases.value)
    }

    @Test
    fun `GIVEN nothing saved and the site answers its HTML page WHEN refreshing THEN the bundled notes stay`() =
        runTest {
            // Given
            prepareScenario(fetchFeed = feeds("en" to HTML_PAGE))

            // When
            val result = repository.refreshReleaseNotes()

            // Then
            assertTrue(result.isSuccess)
            assertEquals(emptyList(), dao.releases.value)
            assertEquals(listOf(bundledNote(language = "en")), repository.observeReleaseNotes().first())
        }

    @Test
    fun `GIVEN nothing saved and the device is offline WHEN refreshing THEN fails and the bundled notes stay`() =
        runTest {
            // Given
            prepareScenario(fetchFeed = { throw IllegalStateException("offline") })

            // When
            val result = repository.refreshReleaseNotes()

            // Then
            assertTrue(result.isFailure)
            assertEquals(emptyList(), dao.releases.value)
            assertEquals(listOf(bundledNote(language = "en")), repository.observeReleaseNotes().first())
        }

    @Test
    fun `GIVEN the refresh is cancelled WHEN refreshing THEN the cancellation reaches the caller`() = runTest {
        // Given
        prepareScenario(fetchFeed = { throw CancellationException("cancelled") })

        // When
        val thrown = runCatching { repository.refreshReleaseNotes() }.exceptionOrNull()

        // Then
        assertIs<CancellationException>(thrown)
    }

    @Test
    fun `GIVEN english WHEN refreshing THEN reads the english feed`() = runTest {
        // Given
        prepareScenario(
            language = Language.ENGLISH,
            fetchFeed = feeds("en" to freshFeed("Fresh note")),
        )

        // When
        repository.refreshReleaseNotes()

        // Then
        assertEquals(listOf("en"), requestedFeeds)
        assertEquals(listOf("en" to "0.0.3"), savedVersions())
    }

    @Test
    fun `GIVEN brazilian portuguese WHEN refreshing THEN reads and saves the portuguese feed`() = runTest {
        // Given
        prepareScenario(
            language = Language.PORTUGUESE_BRAZIL,
            fetchFeed = feeds(
                "pt" to freshFeed("Nota nova"),
                "en" to freshFeed("Fresh note"),
            ),
        )

        // When
        repository.refreshReleaseNotes()

        // Then
        assertEquals(listOf("pt"), requestedFeeds)
        assertEquals(
            listOf(listOf("Nota nova")),
            repository.observeReleaseNotes().first().map(ReleaseNoteModel::changes),
        )
    }

    @Test
    fun `GIVEN spanish WHEN refreshing THEN reads and saves the spanish feed`() = runTest {
        // Given
        prepareScenario(
            language = Language.SPANISH,
            fetchFeed = feeds(
                "es" to freshFeed("Nota nueva"),
                "en" to freshFeed("Fresh note"),
            ),
        )

        // When
        repository.refreshReleaseNotes()

        // Then
        assertEquals(listOf("es"), requestedFeeds)
        assertEquals(listOf("es" to "0.0.3"), savedVersions())
    }

    @Test
    fun `GIVEN no feed for the app language WHEN refreshing THEN saves the english feed under the app language`() =
        runTest {
            // Given
            prepareScenario(
                language = Language.SPANISH,
                fetchFeed = feeds("en" to freshFeed("Fresh note")),
            )

            // When
            val result = repository.refreshReleaseNotes()

            // Then
            assertTrue(result.isSuccess)
            assertEquals(listOf("es", "en"), requestedFeeds)
            assertEquals(listOf("es" to "0.0.3"), savedVersions())
            assertEquals(
                listOf(listOf("Fresh note")),
                repository.observeReleaseNotes().first().map(ReleaseNoteModel::changes),
            )
        }

    @Test
    fun `GIVEN the HTML page for the app language and nothing saved WHEN refreshing THEN saves the english feed`() =
        runTest {
            // Given
            prepareScenario(
                language = Language.PORTUGUESE_BRAZIL,
                fetchFeed = feeds(
                    "pt" to HTML_PAGE,
                    "en" to freshFeed("Fresh note"),
                ),
            )

            // When
            repository.refreshReleaseNotes()

            // Then
            assertEquals(listOf("pt", "en"), requestedFeeds)
            assertEquals(listOf("pt" to "0.0.3"), savedVersions())
        }

    @Test
    fun `GIVEN no feed for the app language and a saved one WHEN refreshing THEN keeps it and skips english`() =
        runTest {
            // Given
            prepareScenario(
                language = Language.PORTUGUESE_BRAZIL,
                saved = savedPortugueseFeed,
                fetchFeed = feeds(
                    "pt" to HTML_PAGE,
                    "en" to freshFeed("Fresh note"),
                ),
            )

            // When
            val result = repository.refreshReleaseNotes()

            // Then
            assertTrue(result.isSuccess)
            assertEquals(listOf("pt"), requestedFeeds)
            assertEquals(savedPortugueseFeed, dao.releases.value)
        }

    @Test
    fun `GIVEN english and the site has no english feed WHEN refreshing THEN asks once and saves nothing`() = runTest {
        // Given
        prepareScenario(
            language = Language.ENGLISH,
            fetchFeed = feeds("pt" to freshFeed("Nota nova")),
        )

        // When
        val result = repository.refreshReleaseNotes()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf("en"), requestedFeeds)
        assertEquals(emptyList(), dao.releases.value)
    }

    @Test
    fun `GIVEN neither the app language nor english has a feed WHEN refreshing THEN keeps the saved feed`() = runTest {
        // Given
        prepareScenario(
            language = Language.PORTUGUESE_BRAZIL,
            saved = savedPortugueseFeed,
            fetchFeed = feeds("en" to HTML_PAGE),
        )

        // When
        val result = repository.refreshReleaseNotes()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(savedPortugueseFeed, dao.releases.value)
    }

    @Test
    fun `GIVEN iOS and a feed with a release only for Android WHEN refreshing THEN that release stays hidden`() =
        runTest {
            // Given
            prepareScenario(
                platform = Platform.Ios,
                fetchFeed = feeds(
                    "en" to
                        """
                        {"releases":[
                          {"version":"0.0.4","date":"2024-03-10","notes":[
                            {"text":"Android only","platforms":["android"]}
                          ]},
                          {"version":"0.0.3","date":"2024-03-10","notes":[
                            {"text":"Android only","platforms":["android"]},
                            {"text":"For iOS","platforms":["ios"]},
                            {"text":"For a watch","platforms":["watch"]},
                            {"text":"For everyone","platforms":["all"]}
                          ]}
                        ]}
                        """.trimIndent(),
                ),
            )

            // When
            repository.refreshReleaseNotes()

            // Then
            assertEquals(listOf("en" to "0.0.3"), savedVersions())
            assertEquals(
                listOf("0.0.3" to listOf("For iOS", "For everyone")),
                repository.observeReleaseNotes().first().map { note -> note.version to note.changes },
            )
        }

    @Test
    fun `GIVEN a feed with betas an undated and a broken release WHEN refreshing THEN shows what can be read`() =
        runTest {
            // Given
            prepareScenario(
                fetchFeed = feeds(
                    "en" to
                        """
                        {"releases":[
                          {"version":"999.0.0","beta":true,"date":"2024-03-10","notes":[
                            {"text":"Coming","platforms":["all"]}
                          ]},
                          {"version":"0.0.4","date":"soon","notes":[{"text":"Undated","platforms":["all"]}]},
                          {"version":"0.0.3","beta":true,"date":"2024-03-10","notes":[
                            {"text":"Old beta","platforms":["all"]}
                          ]},
                          {"notes":[{"text":"No version","platforms":["all"]}]},
                          {"version":"0.0.2","beta":false,"date":"2024-03-10","notes":[
                            {"text":"Stable","platforms":["all"]}
                          ]}
                        ]}
                        """.trimIndent(),
                ),
            )

            // When
            repository.refreshReleaseNotes()

            // Then
            assertEquals(
                listOf(
                    ReleaseNoteModel(
                        version = "0.0.4",
                        changes = listOf("Undated"),
                        dateRepresentation = null,
                    ),
                    ReleaseNoteModel(
                        version = "0.0.2",
                        changes = listOf("Stable"),
                        dateRepresentation = feedDate.toDateRepresentation(),
                    ),
                ),
                repository.observeReleaseNotes().first(),
            )
        }

    @Test
    fun `GIVEN a saved feed and a feed with nothing for the platform WHEN refreshing THEN keeps the saved feed`() =
        runTest {
            // Given
            prepareScenario(
                platform = Platform.Ios,
                saved = savedEnglishFeed,
                fetchFeed = feeds(
                    "en" to
                        """
                        {"releases":[
                          {"version":"0.0.4","date":"2024-03-10","notes":[
                            {"text":"Android only","platforms":["android"]}
                          ]}
                        ]}
                        """.trimIndent(),
                ),
            )

            // When
            val result = repository.refreshReleaseNotes()

            // Then
            assertTrue(result.isSuccess)
            assertEquals(savedEnglishFeed, dao.releases.value)
        }

    @Test
    fun `GIVEN a saved feed behind the build WHEN observing THEN adds the bundled notes of the versions above it`() =
        runTest {
            // Given
            prepareScenario(
                saved = savedEnglishFeed,
                bundledNotes = listOf(
                    bundledNote(
                        version = "0.0.3",
                        text = "Bundled newer note",
                    ),
                    bundledNote(
                        version = "0.0.2",
                        text = "Bundled same note",
                    ),
                    bundledNote(
                        version = "0.0.1",
                        text = "Bundled older note",
                    ),
                ),
            )

            // When
            val notes = repository.observeReleaseNotes().first()

            // Then
            assertEquals(
                listOf(
                    "0.0.2" to listOf("Saved english note"),
                    "0.0.3" to listOf("Bundled newer note"),
                ),
                notes.map { note -> note.version to note.changes },
            )
        }

    @Test
    fun `GIVEN the english feed saved for a language without one WHEN refreshing THEN reads the english feed again`() =
        runTest {
            // Given
            prepareScenario(
                language = Language.SPANISH,
                saved = listOf(
                    savedRelease(
                        id = 3,
                        language = "es",
                        feedLanguage = "en",
                        version = "0.0.2",
                        text = "Saved english note",
                    ),
                ),
                fetchFeed = feeds("en" to freshFeed("Fresh note")),
            )

            // When
            repository.refreshReleaseNotes()

            // Then
            assertEquals(listOf("es", "en"), requestedFeeds)
            assertEquals(listOf("es" to "0.0.3"), savedVersions())
        }

    private fun savedVersions(): List<Pair<String, String>> = dao.releases.value.map { content ->
        content.release.language to content.release.version
    }

    private fun feeds(vararg feeds: Pair<String, String>): suspend (String) -> String? = { language ->
        feeds.toMap()[language]
    }

    private fun freshFeed(text: String): String =
        """
        {"releases":[
          {"version":"0.0.3","beta":false,"date":"$feedDate","notes":[{"text":"$text","platforms":["all"]}]}
        ]}
        """.trimIndent()

    private fun bundledNote(
        version: String,
        text: String,
    ): ReleaseNoteModel = ReleaseNoteModel(
        version = version,
        changes = listOf(text),
        dateRepresentation = null,
    )

    private fun bundledNote(language: String): ReleaseNoteModel = bundledNote(
        version = "0.0.1",
        text = "Bundled $language note",
    )

    private fun savedRelease(
        id: Long,
        language: String,
        feedLanguage: String,
        version: String,
        text: String,
    ): ReleaseNotesReleaseWithNotes = ReleaseNotesReleaseWithNotes(
        release = ReleaseNotesReleaseEntity(
            id = id,
            language = language,
            feedLanguage = feedLanguage,
            version = version,
            isBeta = false,
            date = feedDate.toString(),
        ),
        notes = listOf(
            ReleaseNotesNoteEntity(
                id = id,
                releaseId = id,
                position = 0,
                text = text,
            ),
        ),
    )

    private fun prepareScenario(
        language: Language = Language.ENGLISH,
        platform: Platform = Platform.Android,
        saved: List<ReleaseNotesReleaseWithNotes> = emptyList(),
        bundledNotes: List<ReleaseNoteModel>? = null,
        fetchFeed: suspend (language: String) -> String? = { null },
    ) {
        val recordedFeeds = mutableListOf<String>()
        requestedFeeds = recordedFeeds
        val recordedBundledLanguages = mutableListOf<String>()
        bundledLanguages = recordedBundledLanguages
        dao = FakeReleaseNotesDao(saved)
        repository = ReleaseNotesRepositoryImpl(
            remoteDataSource = { feedLanguage ->
                recordedFeeds += feedLanguage
                fetchFeed(feedLanguage)
            },
            bundledDataSource = { bundledLanguage ->
                recordedBundledLanguages += bundledLanguage
                bundledNotes ?: listOf(bundledNote(bundledLanguage))
            },
            releaseNotesDao = dao,
            feedParser = ReleaseNotesFeedParser(),
            savedReleaseNotesMapper = SavedReleaseNotesMapper(platform),
            languageMapper = ReleaseNotesLanguageMapper(),
            languageProvider = FixedLanguageProvider(language),
        )
    }

    private companion object {
        const val HTML_PAGE = "<!DOCTYPE html><html><head><title>Bible Planner</title></head><body></body></html>"
    }
}

private class FixedLanguageProvider(
    private val appLanguage: Language,
) : LanguageProvider {
    override fun getDeviceLanguage(): Language = error("unused")

    override fun getAppLanguage(): Language = appLanguage
}

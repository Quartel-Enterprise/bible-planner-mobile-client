package com.quare.bibleplanner.feature.releasenotes.data.mapper

import com.quare.bibleplanner.core.date.toDateRepresentation
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesReleaseEntity
import com.quare.bibleplanner.core.provider.room.relation.ReleaseNotesReleaseWithNotes
import com.quare.bibleplanner.feature.releasenotes.data.model.ReleaseNotesFeedNote
import com.quare.bibleplanner.feature.releasenotes.data.model.ReleaseNotesFeedRelease
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.generated.ReleaseNotesBuildKonfig
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SavedReleaseNotesMapperTest {
    private val releaseDate = LocalDate(
        year = 2024,
        month = 3,
        day = 10,
    )

    private val everyPlatformRelease = ReleaseNotesFeedRelease(
        version = "2.15.0",
        isBeta = false,
        date = releaseDate,
        notes = listOf(
            ReleaseNotesFeedNote(
                text = "ios note",
                platforms = listOf("ios"),
            ),
            ReleaseNotesFeedNote(
                text = "all note",
                platforms = listOf("all"),
            ),
            ReleaseNotesFeedNote(
                text = "android note",
                platforms = listOf("android"),
            ),
            ReleaseNotesFeedNote(
                text = "mac note",
                platforms = listOf("mac"),
            ),
            ReleaseNotesFeedNote(
                text = "web note",
                platforms = listOf("web"),
            ),
            ReleaseNotesFeedNote(
                text = "phones note",
                platforms = listOf("android", "ios"),
            ),
        ),
    )

    private lateinit var mapper: SavedReleaseNotesMapper

    @Test
    fun `GIVEN Android WHEN mapping the feed THEN keeps the notes for all and for android in the order of the feed`() {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(everyPlatformRelease),
        )

        // Then
        assertEquals(listOf("all note", "android note", "phones note"), entities.single().orderedTexts())
    }

    @Test
    fun `GIVEN iOS WHEN mapping the feed THEN keeps the notes for all and for ios in the order of the feed`() {
        // Given
        prepareScenario(platform = Platform.Ios)

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(everyPlatformRelease),
        )

        // Then
        assertEquals(listOf("ios note", "all note", "phones note"), entities.single().orderedTexts())
    }

    @Test
    fun `GIVEN macOS WHEN mapping the feed THEN keeps the notes for all and for mac`() {
        // Given
        prepareScenario(platform = Platform.Desktop.MacOs)

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(everyPlatformRelease),
        )

        // Then
        assertEquals(listOf("all note", "mac note"), entities.single().orderedTexts())
    }

    @Test
    fun `GIVEN Linux WHEN mapping the feed THEN keeps the notes for all and for mac`() {
        // Given
        prepareScenario(platform = Platform.Desktop.Linux)

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(everyPlatformRelease),
        )

        // Then
        assertEquals(listOf("all note", "mac note"), entities.single().orderedTexts())
    }

    @Test
    fun `GIVEN Windows WHEN mapping the feed THEN keeps the notes for all and for mac`() {
        // Given
        prepareScenario(platform = Platform.Desktop.Windows)

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(everyPlatformRelease),
        )

        // Then
        assertEquals(listOf("all note", "mac note"), entities.single().orderedTexts())
    }

    @Test
    fun `GIVEN the web WHEN mapping the feed THEN keeps the notes for all and for web`() {
        // Given
        prepareScenario(platform = Platform.Web)

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(everyPlatformRelease),
        )

        // Then
        assertEquals(listOf("all note", "web note"), entities.single().orderedTexts())
    }

    @Test
    fun `GIVEN a note only for platforms this version does not know WHEN mapping the feed THEN leaves the note out`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val release = everyPlatformRelease.copy(
            notes = listOf(
                ReleaseNotesFeedNote(
                    text = "watch note",
                    platforms = listOf("watch", "tv"),
                ),
                ReleaseNotesFeedNote(
                    text = "watch and android note",
                    platforms = listOf("watch", "android"),
                ),
                ReleaseNotesFeedNote(
                    text = "no platform note",
                    platforms = emptyList(),
                ),
            ),
        )

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(release),
        )

        // Then
        assertEquals(listOf("watch and android note"), entities.single().orderedTexts())
    }

    @Test
    fun `GIVEN a release with nothing for the platform WHEN mapping the feed THEN leaves the release out`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val releases = listOf(
            everyPlatformRelease.copy(version = "2.16.0"),
            everyPlatformRelease.copy(
                version = "2.15.0",
                notes = listOf(
                    ReleaseNotesFeedNote(
                        text = "ios note",
                        platforms = listOf("ios"),
                    ),
                ),
            ),
            everyPlatformRelease.copy(
                version = "2.14.5",
                notes = emptyList(),
            ),
            everyPlatformRelease.copy(version = "2.14.0"),
        )

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = releases,
        )

        // Then
        assertEquals(
            listOf("2.16.0", "2.14.0"),
            entities.map { content -> content.release.version },
        )
    }

    @Test
    fun `GIVEN a dated beta WHEN mapping the feed THEN saves its languages version beta flag and date`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val release = everyPlatformRelease.copy(
            version = "2.16.0",
            isBeta = true,
        )

        // When
        val entities = mapper.mapToEntities(
            language = "pt",
            feedLanguage = "en",
            releases = listOf(release),
        )

        // Then
        val saved = entities.single().release
        assertEquals(
            listOf("pt", "en", "2.16.0", true, "2024-03-10"),
            listOf(saved.language, saved.feedLanguage, saved.version, saved.isBeta, saved.date),
        )
    }

    @Test
    fun `GIVEN a feed release without a date WHEN mapping the feed THEN saves it without a date`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val release = everyPlatformRelease.copy(date = null)

        // When
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(release),
        )

        // Then
        assertEquals(null, entities.single().release.date)
    }

    @Test
    fun `GIVEN a saved release with a date WHEN mapping to models THEN tells the date of the release`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val saved = listOf(
            savedRelease(
                version = "0.0.1",
                isBeta = false,
                date = "2024-03-10",
            ),
        )

        // When
        val models = mapper.mapToModels(saved)

        // Then
        assertEquals(
            listOf(
                ReleaseNoteModel(
                    version = "0.0.1",
                    changes = listOf("first note", "second note"),
                    dateRepresentation = releaseDate.toDateRepresentation(),
                ),
            ),
            models,
        )
    }

    @Test
    fun `GIVEN a saved release without a date WHEN mapping to models THEN keeps the release without a date`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val saved = listOf(
            savedRelease(
                version = "0.0.1",
                isBeta = false,
                date = null,
            ),
        )

        // When
        val models = mapper.mapToModels(saved)

        // Then
        assertEquals(
            listOf(
                ReleaseNoteModel(
                    version = "0.0.1",
                    changes = listOf("first note", "second note"),
                    dateRepresentation = null,
                ),
            ),
            models,
        )
    }

    @Test
    fun `GIVEN a feed mapped to entities WHEN mapping them back to models THEN the notes keep the order of the feed`() {
        // Given
        prepareScenario(platform = Platform.Ios)
        val entities = mapper.mapToEntities(
            language = "en",
            feedLanguage = "en",
            releases = listOf(everyPlatformRelease.copy(version = "0.0.1")),
        )

        // When
        val models = mapper.mapToModels(entities)

        // Then
        assertEquals(listOf("ios note", "all note", "phones note"), models.single().changes)
    }

    @Test
    fun `GIVEN a beta older than the installed version WHEN mapping to models THEN hides it`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val saved = listOf(
            savedRelease(
                version = "0.0.2",
                isBeta = true,
                date = null,
            ),
            savedRelease(
                version = "0.0.1",
                isBeta = false,
                date = null,
            ),
        )

        // When
        val models = mapper.mapToModels(saved)

        // Then
        assertEquals(listOf("0.0.1"), models.map(ReleaseNoteModel::version))
    }

    @Test
    fun `GIVEN a beta of the installed version WHEN mapping to models THEN shows it`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val saved = listOf(
            savedRelease(
                version = ReleaseNotesBuildKonfig.APP_VERSION,
                isBeta = true,
                date = null,
            ),
        )

        // When
        val models = mapper.mapToModels(saved)

        // Then
        assertEquals(listOf(ReleaseNotesBuildKonfig.APP_VERSION), models.map(ReleaseNoteModel::version))
    }

    @Test
    fun `GIVEN a beta newer than the installed version WHEN mapping to models THEN hides it`() {
        // Given
        prepareScenario(platform = Platform.Android)
        val saved = listOf(
            savedRelease(
                version = "999.0.0",
                isBeta = true,
                date = null,
            ),
        )

        // When
        val models = mapper.mapToModels(saved)

        // Then
        assertEquals(emptyList(), models.map(ReleaseNoteModel::version))
    }

    private fun ReleaseNotesReleaseWithNotes.orderedTexts(): List<String> = notes
        .sortedBy(ReleaseNotesNoteEntity::position)
        .map(ReleaseNotesNoteEntity::text)

    private fun savedRelease(
        version: String,
        isBeta: Boolean,
        date: String?,
    ): ReleaseNotesReleaseWithNotes = ReleaseNotesReleaseWithNotes(
        release = ReleaseNotesReleaseEntity(
            id = 1,
            language = "en",
            feedLanguage = "en",
            version = version,
            isBeta = isBeta,
            date = date,
        ),
        notes = listOf(
            ReleaseNotesNoteEntity(
                id = 2,
                releaseId = 1,
                position = 1,
                text = "second note",
            ),
            ReleaseNotesNoteEntity(
                id = 1,
                releaseId = 1,
                position = 0,
                text = "first note",
            ),
        ),
    )

    private fun prepareScenario(platform: Platform) {
        mapper = SavedReleaseNotesMapper(platform)
    }
}

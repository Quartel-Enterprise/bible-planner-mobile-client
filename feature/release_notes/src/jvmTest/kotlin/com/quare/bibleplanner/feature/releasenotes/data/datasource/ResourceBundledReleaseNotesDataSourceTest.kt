package com.quare.bibleplanner.feature.releasenotes.data.datasource

import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.jsonreader.JsonResourceReader
import com.quare.bibleplanner.feature.releasenotes.data.mapper.PlatformReleaseNotesMapper
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class ResourceBundledReleaseNotesDataSourceTest {
    private lateinit var dataSource: ResourceBundledReleaseNotesDataSource

    @Test
    fun `GIVEN the english files WHEN reading the bundled notes THEN reads the english notes without dates`() =
        runTest {
            // Given
            prepareScenario(platform = Platform.Android)

            // When
            val notes = dataSource.readReleaseNotes("en")

            // Then
            assertEquals(
                ReleaseNoteModel(
                    version = FIRST_VERSION,
                    changes = listOf("The first version of Bible Planner 🚀."),
                    dateRepresentation = null,
                ),
                notes.single { it.version == FIRST_VERSION },
            )
            assertTrue(notes.all { it.dateRepresentation == null })
        }

    @Test
    fun `GIVEN the portuguese files WHEN reading the bundled notes THEN reads the portuguese notes`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        val notes = dataSource.readReleaseNotes("pt")

        // Then
        assertEquals(
            listOf("A primeira versão do Bible Planner 🚀."),
            notes.single { it.version == FIRST_VERSION }.changes,
        )
    }

    @Test
    fun `GIVEN the spanish files WHEN reading the bundled notes THEN reads the spanish notes`() = runTest {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        val notes = dataSource.readReleaseNotes("es")

        // Then
        assertEquals(
            listOf("La primera versão de Bible Planner 🚀."),
            notes.single { it.version == FIRST_VERSION }.changes,
        )
    }

    @Test
    fun `GIVEN iOS WHEN reading the bundled notes THEN keeps the common notes followed by the iOS ones`() = runTest {
        // Given
        prepareScenario(platform = Platform.Ios)

        // When
        val notes = dataSource.readReleaseNotes("en")

        // Then
        assertEquals(
            listOf(
                "Add transition animation when navigating from plans screen to the day details screen. " +
                    "The animation was added in the words for the day and week.",
                "Animate progress counters for day and progress in plans screen and day details screen.",
                "Add visibility animation to the \"go to unread\" button.",
                "Add English and Spanish localization for app name.",
            ),
            notes.single { it.version == "1.2.0" }.changes,
        )
    }

    private fun prepareScenario(platform: Platform) {
        dataSource = ResourceBundledReleaseNotesDataSource(
            jsonResourceReader = JsonResourceReader(),
            platformReleaseNotesMapper = PlatformReleaseNotesMapper(platform),
        )
    }

    private companion object {
        const val FIRST_VERSION = "1.0.0"
    }
}

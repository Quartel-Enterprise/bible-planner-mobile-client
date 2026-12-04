package com.quare.bibleplanner.feature.releasenotes.presentation.factory

import com.quare.bibleplanner.core.date.DateRepresentation
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.generated.ReleaseNotesBuildKonfig
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class ReleaseNotesUiStateFactoryTest {
    private lateinit var factory: ReleaseNotesUiStateFactory

    private val upcomingNote = ReleaseNoteModel(
        version = "999.0.0",
        changes = listOf("Something new"),
        dateRepresentation = null,
    )
    private val latestNote = ReleaseNoteModel(
        version = "0.0.3",
        changes = listOf("Latest change"),
        dateRepresentation = DateRepresentation.Yesterday,
    )
    private val undatedNote = ReleaseNoteModel(
        version = "0.0.2",
        changes = listOf("Read from the bundled files"),
        dateRepresentation = null,
    )
    private val pastNote = ReleaseNoteModel(
        version = "0.0.1",
        changes = listOf("First change"),
        dateRepresentation = DateRepresentation.LastMonth,
    )

    @Test
    fun `GIVEN the loading screen WHEN creating the initial state THEN starts loading`() {
        // Given
        factory = ReleaseNotesUiStateFactory()

        // When
        val state = factory.createInitialState()

        // Then
        assertEquals(ReleaseNotesUiState.Loading, state)
    }

    @Test
    fun `GIVEN upcoming and published notes WHEN creating the state THEN splits them into the three tabs`() {
        // Given
        factory = ReleaseNotesUiStateFactory()
        val notes = listOf(upcomingNote, latestNote, undatedNote, pastNote)

        // When
        val state = factory.create(
            notes = notes,
            selectedTab = null,
        )

        // Then
        assertEquals(
            ReleaseNotesUiState.Success(
                latestRelease = latestNote,
                upcomingReleases = listOf(upcomingNote),
                pastReleases = listOf(undatedNote, pastNote),
                currentTab = ReleaseNotesTab.LATEST,
                availableTabs = listOf(
                    ReleaseNotesTab.PAST_VERSIONS,
                    ReleaseNotesTab.LATEST,
                    ReleaseNotesTab.UPCOMING,
                ),
            ),
            state,
        )
    }

    @Test
    fun `GIVEN no upcoming notes WHEN creating the state THEN hides the upcoming tab`() {
        // Given
        factory = ReleaseNotesUiStateFactory()
        val notes = listOf(latestNote, pastNote)

        // When
        val state = factory.create(
            notes = notes,
            selectedTab = null,
        )

        // Then
        assertEquals(
            listOf(ReleaseNotesTab.PAST_VERSIONS, ReleaseNotesTab.LATEST),
            assertIs<ReleaseNotesUiState.Success>(state).availableTabs,
        )
    }

    @Test
    fun `GIVEN a selected tab the notes still have WHEN creating the state THEN keeps it`() {
        // Given
        factory = ReleaseNotesUiStateFactory()
        val notes = listOf(latestNote, pastNote)

        // When
        val state = factory.create(
            notes = notes,
            selectedTab = ReleaseNotesTab.PAST_VERSIONS,
        )

        // Then
        assertEquals(ReleaseNotesTab.PAST_VERSIONS, assertIs<ReleaseNotesUiState.Success>(state).currentTab)
    }

    @Test
    fun `GIVEN a selected tab the notes no longer have WHEN creating the state THEN goes back to the latest`() {
        // Given
        factory = ReleaseNotesUiStateFactory()
        val notes = listOf(latestNote, pastNote)

        // When
        val state = factory.create(
            notes = notes,
            selectedTab = ReleaseNotesTab.UPCOMING,
        )

        // Then
        assertEquals(ReleaseNotesTab.LATEST, assertIs<ReleaseNotesUiState.Success>(state).currentTab)
    }

    @Test
    fun `GIVEN undated notes of the installed version and an older one WHEN creating the state THEN publishes them`() {
        // Given
        factory = ReleaseNotesUiStateFactory()
        val installedNote = ReleaseNoteModel(
            version = ReleaseNotesBuildKonfig.APP_VERSION,
            changes = listOf("What you are running"),
            dateRepresentation = null,
        )
        val notes = listOf(upcomingNote, installedNote, undatedNote)

        // When
        val state = factory.create(
            notes = notes,
            selectedTab = null,
        )

        // Then
        val success = assertIs<ReleaseNotesUiState.Success>(state)
        assertEquals(installedNote, success.latestRelease)
        assertEquals(listOf(undatedNote), success.pastReleases)
        assertEquals(listOf(upcomingNote), success.upcomingReleases)
    }

    @Test
    fun `GIVEN only upcoming notes WHEN creating the state THEN there is no latest release`() {
        // Given
        factory = ReleaseNotesUiStateFactory()
        val notes = listOf(upcomingNote)

        // When
        val state = factory.create(
            notes = notes,
            selectedTab = ReleaseNotesTab.UPCOMING,
        )

        // Then
        assertEquals(
            ReleaseNotesUiState.Success(
                latestRelease = null,
                upcomingReleases = listOf(upcomingNote),
                pastReleases = emptyList(),
                currentTab = ReleaseNotesTab.UPCOMING,
                availableTabs = listOf(
                    ReleaseNotesTab.PAST_VERSIONS,
                    ReleaseNotesTab.LATEST,
                    ReleaseNotesTab.UPCOMING,
                ),
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a dated version above the installed one WHEN creating the state THEN it is the latest`() {
        // Given
        factory = ReleaseNotesUiStateFactory()
        val releasedAheadNote = upcomingNote.copy(dateRepresentation = DateRepresentation.Today)
        val notes = listOf(releasedAheadNote, latestNote, pastNote)

        // When
        val state = factory.create(
            notes = notes,
            selectedTab = null,
        )

        // Then
        assertEquals(
            ReleaseNotesUiState.Success(
                latestRelease = releasedAheadNote,
                upcomingReleases = emptyList(),
                pastReleases = listOf(latestNote, pastNote),
                currentTab = ReleaseNotesTab.LATEST,
                availableTabs = listOf(
                    ReleaseNotesTab.PAST_VERSIONS,
                    ReleaseNotesTab.LATEST,
                ),
            ),
            state,
        )
    }
}

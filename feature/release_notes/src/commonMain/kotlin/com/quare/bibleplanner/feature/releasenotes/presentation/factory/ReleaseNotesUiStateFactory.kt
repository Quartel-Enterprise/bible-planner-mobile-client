package com.quare.bibleplanner.feature.releasenotes.presentation.factory

import com.quare.bibleplanner.core.utils.version.VersionComparator
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.generated.ReleaseNotesBuildKonfig
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState

class ReleaseNotesUiStateFactory {
    private val appVersion = ReleaseNotesBuildKonfig.APP_VERSION

    fun createInitialState(): ReleaseNotesUiState = ReleaseNotesUiState.Loading

    /*
     * Why: the notes arrive more than once, the saved or bundled ones and then the refreshed feed, so the tab the
     * person is on is kept while the new notes still have it.
     */
    fun create(
        notes: List<ReleaseNoteModel>,
        selectedTab: ReleaseNotesTab?,
    ): ReleaseNotesUiState {
        val upcoming = notes.filter { note ->
            VersionComparator.compare(note.version, appVersion) > 0
        }

        // Why: undated versions count too: the bundled files, read while the device has no feed, tell no date.
        val publishedNotes = notes.filter { note ->
            VersionComparator.compare(note.version, appVersion) <= 0
        }

        val tabs = ReleaseNotesTab.entries.filter { tab ->
            tab != ReleaseNotesTab.UPCOMING || upcoming.isNotEmpty()
        }

        return ReleaseNotesUiState.Success(
            latestRelease = publishedNotes.firstOrNull(),
            upcomingReleases = upcoming,
            pastReleases = publishedNotes.drop(1),
            availableTabs = tabs,
            currentTab = selectedTab?.takeIf { tab -> tab in tabs } ?: ReleaseNotesTab.LATEST,
        )
    }
}

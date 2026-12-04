package com.quare.bibleplanner.feature.releasenotes.presentation.factory

import com.quare.bibleplanner.core.utils.version.VersionComparator
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.domain.utils.installedVersion
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState

class ReleaseNotesUiStateFactory {
    fun createInitialState(): ReleaseNotesUiState = ReleaseNotesUiState.Loading

    /*
     * Why: the notes arrive more than once, the saved or bundled ones and then the refreshed feed, so the tab the
     * person is on is kept while the new notes still have it.
     */
    fun create(
        notes: List<ReleaseNoteModel>,
        selectedTab: ReleaseNotesTab?,
    ): ReleaseNotesUiState {
        val (aheadNotes, reachedNotes) = notes.partition { note ->
            VersionComparator.compare(note.version, installedVersion) > 0
        }

        /*
         * Why: a version ahead of the installed one with a date is out already, the feed dated its release, so it is
         * the latest, with its page to open. Undated, it is in the making: the bundled notes of a build ahead of the
         * stores. Undated versions at or below the installed one are out too: the bundled files tell no date.
         */
        val (releasedAheadNotes, upcoming) = aheadNotes.partition { note -> note.dateRepresentation != null }
        val publishedNotes = releasedAheadNotes + reachedNotes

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

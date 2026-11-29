package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.date.DateRepresentation
import com.quare.bibleplanner.feature.releasenotes.presentation.mapper.toVisibleNotes
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiState

/*
 * Why: the mapping of ReleaseNotesPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun ReleaseNotesUiState.toJs(): JsReleaseNotesState = when (this) {
    ReleaseNotesUiState.Loading -> createEmptyState(status = "loading")

    ReleaseNotesUiState.Error -> createEmptyState(status = "error")

    is ReleaseNotesUiState.Success -> JsReleaseNotesState(
        status = "success",
        tabs = availableTabs.map { tab -> tab.key }.toTypedArray(),
        currentTab = currentTab.key,
        notes = toVisibleNotes()
            .map { visibleNote ->
                JsReleaseNote(
                    version = visibleNote.note.version,
                    changes = visibleNote.note.changes.toTypedArray(),
                    type = visibleNote.type.name.lowercase(),
                    isClickable = visibleNote.type.isClickable,
                    date = visibleNote.note.dateRepresentation?.toJs(),
                )
            }.toTypedArray(),
    )
}

internal fun String.toReleaseNotesTab(): ReleaseNotesTab? =
    ReleaseNotesTab.entries.firstOrNull { tab -> tab.key == this }

private val ReleaseNotesTab.key: String
    get() = name.lowercase()

private fun createEmptyState(status: String): JsReleaseNotesState = JsReleaseNotesState(
    status = status,
    tabs = emptyArray(),
    currentTab = null,
    notes = emptyArray(),
)

/*
 * Why: internal, since the chat history words its older conversations the same way, as do an account's last login and
 * a device older than a day (AccountDetailsJsMapping).
 */
internal fun DateRepresentation.toJs(): JsRelativeDate = when (this) {
    DateRepresentation.Today -> JsRelativeDate(
        kind = "today",
        count = null,
        date = null,
    )

    DateRepresentation.Yesterday -> JsRelativeDate(
        kind = "yesterday",
        count = null,
        date = null,
    )

    DateRepresentation.Tomorrow -> JsRelativeDate(
        kind = "tomorrow",
        count = null,
        date = null,
    )

    is DateRepresentation.DaysAgo -> JsRelativeDate(
        kind = "days_ago",
        count = days,
        date = null,
    )

    DateRepresentation.LastWeek -> JsRelativeDate(
        kind = "last_week",
        count = null,
        date = null,
    )

    is DateRepresentation.WeeksAgo -> JsRelativeDate(
        kind = "weeks_ago",
        count = weeks,
        date = null,
    )

    DateRepresentation.LastMonth -> JsRelativeDate(
        kind = "last_month",
        count = null,
        date = null,
    )

    is DateRepresentation.MonthsAgo -> JsRelativeDate(
        kind = "months_ago",
        count = months,
        date = null,
    )

    is DateRepresentation.Custom -> JsRelativeDate(
        kind = "date",
        count = null,
        date = date.toString(),
    )
}

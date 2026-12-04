@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiAction
import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesUiEvent
import com.quare.bibleplanner.feature.releasenotes.presentation.viewmodel.ReleaseNotesViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed ReleaseNotesUiState, a List or an enum, so the release notes cross as plain
 * values: status is "loading", "error" or "success"; tabs and currentTab are ReleaseNotesTab keys ("latest",
 * "upcoming", "past_versions"), empty and null until the notes load; notes are the current tab's.
 */
class JsReleaseNotesState internal constructor(
    val status: String,
    val tabs: Array<String>,
    val currentTab: String?,
    val notes: Array<JsReleaseNote>,
)

/*
 * Why: type is "latest", "upcoming" or "past"; an upcoming version has no GitHub page yet, so it isn't clickable. date
 * is null for the bundled notes, read while the device has no feed.
 */
class JsReleaseNote internal constructor(
    val version: String,
    val changes: Array<String>,
    val type: String,
    val isClickable: Boolean,
    val date: JsRelativeDate?,
)

/*
 * Why: the shared DateRepresentation, which the web words in its own locale. kind is "today", "yesterday", "tomorrow",
 * "days_ago", "last_week", "weeks_ago", "last_month", "months_ago" (count holds how many) or "date" (date holds an ISO
 * date).
 */
class JsRelativeDate internal constructor(
    val kind: String,
    val count: Int?,
    val date: String?,
)

/*
 * Why: the JS analogue of the release notes' native screen: React reaches the ViewModel through this presenter, which
 * maps its state to exported types and clears its ViewModelHolder on dispose(). The ViewModel leaves through the
 * shared back stack, and asks the web to open GitHub pages through observeOpenUrl.
 */
class ReleaseNotesPresenter {
    private val holder = ViewModelHolder(ReleaseNotesViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsReleaseNotesState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeOpenUrl(onOpenUrl: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is ReleaseNotesUiAction.OpenUrl -> onOpenUrl(action.url)
            }
        }
        return JsWatch(watch::cancel)
    }

    // Why: a key that names no tab (a stale render) is ignored.
    fun handleTabSelected(tab: String) {
        val releaseNotesTab = tab.toReleaseNotesTab() ?: return
        send(ReleaseNotesUiEvent.OnTabSelected(releaseNotesTab))
    }

    fun handleBackClick() {
        send(ReleaseNotesUiEvent.OnBackClicked)
    }

    fun handleAllReleasesClick() {
        send(ReleaseNotesUiEvent.OnGithubAllReleasesClicked)
    }

    fun handleVersionClick(version: String) {
        send(ReleaseNotesUiEvent.OnGithubVersionClicked(version))
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ReleaseNotesUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

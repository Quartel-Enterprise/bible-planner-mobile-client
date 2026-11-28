@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.bibleversion.presentation.BibleVersionViewModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed BibleVersionsUiState, a Map keyed by an enum or a Long, so the versions cross
 * as plain values: status is "loading", "error" or "success", and groups (empty until it succeeds) keep the order the
 * ViewModel gives the languages.
 */
class JsBibleVersionsState internal constructor(
    val status: String,
    val groups: Array<JsBibleVersionGroup>,
)

// Why: language is the Language's locale tag ("en", "pt-BR", "es"), as the other presenters give it; the web names it.
class JsBibleVersionGroup internal constructor(
    val language: String,
    val versions: Array<JsBibleVersion>,
)

/*
 * Why: downloadStatus is "not_started", "downloading", "paused" or "downloaded", progress the download's share from
 * 0 to 1 (0 unless it is in progress) and progressText that share as the apps write the percentage ("" unless in
 * progress). sizeInBytes is null when the server didn't say, and downloadedBytes the part of it downloaded (null unless
 * in progress with a size).
 */
class JsBibleVersion internal constructor(
    val id: String,
    val name: String,
    val isSelected: Boolean,
    val hasPendingUpdate: Boolean,
    val downloadStatus: String,
    val progress: Double,
    val progressText: String,
    val sizeInBytes: Double?,
    val downloadedBytes: Double?,
)

/*
 * Why: the Bible version sheet, a dialog route. React reaches its ViewModel through this presenter, which maps its
 * state to exported types and clears its ViewModelHolder on dispose(). The web's Koin graph downloads versions in the
 * page (InProcessBibleVersionDownloader), so download, pause, resume and update work as on the other platforms while
 * the page stays open; delete opens the shared confirmation route, and dismiss pops the sheet.
 */
class BibleVersionPresenter {
    private val holder = ViewModelHolder(BibleVersionViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsBibleVersionsState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun handleSelect(versionId: String) {
        send(BibleVersionUiEvent.OnSelect(versionId))
    }

    fun handleDownload(versionId: String) {
        send(BibleVersionUiEvent.OnDownload(versionId))
    }

    fun handlePause(versionId: String) {
        send(BibleVersionUiEvent.OnPause(versionId))
    }

    fun handleResume(versionId: String) {
        send(BibleVersionUiEvent.OnResume(versionId))
    }

    fun handleUpdate(versionId: String) {
        send(BibleVersionUiEvent.OnUpdate(versionId))
    }

    fun handleDelete(versionId: String) {
        send(BibleVersionUiEvent.OnDelete(versionId))
    }

    fun handleRetry() {
        send(BibleVersionUiEvent.TryToDownloadBibleVersionsAgain)
    }

    fun handleDismiss() {
        send(BibleVersionUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: BibleVersionUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

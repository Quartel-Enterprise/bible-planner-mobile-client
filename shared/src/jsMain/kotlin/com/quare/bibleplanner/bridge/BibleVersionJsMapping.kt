package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState

/*
 * Why: the mapping of BibleVersionPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun BibleVersionsUiState.toJs(): JsBibleVersionsState = when (this) {
    BibleVersionsUiState.Loading -> JsBibleVersionsState(
        status = "loading",
        groups = emptyArray(),
    )

    BibleVersionsUiState.Error -> JsBibleVersionsState(
        status = "error",
        groups = emptyArray(),
    )

    is BibleVersionsUiState.Success -> JsBibleVersionsState(
        status = "success",
        groups = data
            .map { (language, versions) ->
                JsBibleVersionGroup(
                    language = language.toLocaleTag(),
                    versions = versions.map { version -> version.toJs() }.toTypedArray(),
                )
            }.toTypedArray(),
    )
}

private fun BibleModel.toJs(): JsBibleVersion = JsBibleVersion(
    id = version.id,
    name = version.name,
    isSelected = isSelected,
    hasPendingUpdate = hasPendingUpdate,
    downloadStatus = when (downloadStatus) {
        DownloadStatusModel.NotStarted -> "not_started"
        is DownloadStatusModel.InProgress.Downloading -> "downloading"
        is DownloadStatusModel.InProgress.Paused -> "paused"
        DownloadStatusModel.Downloaded -> "downloaded"
    },
    progress = inProgress?.progress?.toDouble() ?: 0.0,
    progressText = inProgress?.progressStr.orEmpty(),
    sizeInBytes = version.size?.toDouble(),
    downloadedBytes = findDownloadedBytes()?.toDouble(),
)

// Why: the same Long truncation the apps' rows use for the downloaded part of the size.
private fun BibleModel.findDownloadedBytes(): Long? {
    val progress = inProgress?.progress ?: return null
    val size = version.size ?: return null
    return (size * progress).toLong()
}

private val BibleModel.inProgress: DownloadStatusModel.InProgress?
    get() = downloadStatus as? DownloadStatusModel.InProgress

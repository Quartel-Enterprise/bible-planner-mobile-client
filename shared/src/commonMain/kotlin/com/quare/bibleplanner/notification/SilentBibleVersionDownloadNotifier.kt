package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier

// Why: the web has no system notification for a download; the Bible version list already shows its progress.
internal class SilentBibleVersionDownloadNotifier : BibleVersionDownloadNotifier {
    override suspend fun showProgress(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {}

    override suspend fun showComplete(
        versionId: String,
        versionName: String,
    ) {}

    override suspend fun showPaused(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {}

    override suspend fun showError(
        versionId: String,
        versionName: String,
    ) {}

    override suspend fun dismiss(versionId: String) {}
}

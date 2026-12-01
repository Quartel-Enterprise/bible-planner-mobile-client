package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier

/*
 * Why: a Mac app keeps running while it downloads, and the Bible version sheet already shows the progress, so the
 * macOS app posts no notification for it yet (a finished download could, once it asks for the permission).
 */
internal class MacosBibleVersionDownloadNotifier : BibleVersionDownloadNotifier {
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

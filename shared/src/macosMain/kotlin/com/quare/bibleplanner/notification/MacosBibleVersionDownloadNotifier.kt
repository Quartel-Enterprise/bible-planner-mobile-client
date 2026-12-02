package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier

/*
 * Why: the Mac has no Live Activity, and the Bible version list already shows a download's progress, so the Mac app
 * only posts the notification when a download ends, as the iOS app does next to its Live Activity.
 */
internal class MacosBibleVersionDownloadNotifier : BibleVersionDownloadNotifier {
    private val notifications = DownloadResultNotifications()

    override suspend fun showProgress(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {}

    override suspend fun showPaused(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {}

    override suspend fun showComplete(
        versionId: String,
        versionName: String,
    ) {
        notifications.showComplete(versionId, versionName)
    }

    override suspend fun showError(
        versionId: String,
        versionName: String,
    ) {
        notifications.showError(versionId, versionName)
    }

    override suspend fun dismiss(versionId: String) {
        notifications.remove(versionId)
    }
}

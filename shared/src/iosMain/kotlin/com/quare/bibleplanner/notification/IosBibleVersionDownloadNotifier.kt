package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.model.Navigator

internal class IosBibleVersionDownloadNotifier(
    private val liveActivity: IosDownloadLiveActivity,
    navigator: Navigator,
) : BibleVersionDownloadNotifier {
    init {
        NotificationTapRouter.setNavigator(navigator)
    }

    private val notifications = DownloadResultNotifications()

    override suspend fun showProgress(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {
        liveActivity.showProgress(
            versionId = versionId,
            versionName = versionName,
            progress = progress,
        )
    }

    override suspend fun showPaused(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {
        liveActivity.showPaused(
            versionId = versionId,
            onShown = {},
        )
    }

    override suspend fun showComplete(
        versionId: String,
        versionName: String,
    ) {
        notifications.showComplete(versionId, versionName)
        liveActivity.showComplete(versionId)
    }

    override suspend fun showError(
        versionId: String,
        versionName: String,
    ) {
        notifications.showError(versionId, versionName)
        liveActivity.dismiss(versionId)
    }

    /*
     * Why: pausing also dismisses, but a paused download keeps its Live Activity with the resume
     * button, so the facade decides when the Live Activity goes away.
     */
    override suspend fun dismiss(versionId: String) {
        notifications.remove(versionId)
    }
}

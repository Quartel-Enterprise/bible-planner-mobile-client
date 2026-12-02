package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import org.koin.mp.KoinPlatform

/*
 * Why: a tap can launch the app before anything builds the download notifier, so the router reads the Navigator from
 * Koin, whose buffered commands wait for the root to follow them.
 */
object NotificationTapRouter {
    // Why: `notificationId` tells a failed download's notification from a finished one; null for the Live Activity.
    fun routeToBibleVersions(notificationId: String?) {
        val koin = KoinPlatform.getKoinOrNull() ?: return
        val navigator = koin.getOrNull<Navigator>() ?: return
        val trackEvent = koin.get<TrackEvent>()
        trackEvent(
            name = AnalyticsEventNames.NOTIFICATION_OPENED,
            params = mapOf(AnalyticsParams.TYPE to getAnalyticsType(notificationId)),
        )
        navigator.navigate(BibleVersionSelectorRoute)
    }

    private fun getAnalyticsType(notificationId: String?): String = if (
        notificationId != null && DownloadResultNotifications.isError(notificationId)
    ) {
        NotificationAnalyticsType.VERSION_DOWNLOAD_ERROR
    } else {
        NotificationAnalyticsType.VERSION_DOWNLOAD_COMPLETE
    }
}

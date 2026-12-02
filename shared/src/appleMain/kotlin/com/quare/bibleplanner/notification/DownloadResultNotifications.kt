package com.quare.bibleplanner.notification

import bibleplanner.shared.generated.resources.Res
import bibleplanner.shared.generated.resources.notification_complete_message
import bibleplanner.shared.generated.resources.notification_complete_title
import bibleplanner.shared.generated.resources.notification_error_message
import bibleplanner.shared.generated.resources.notification_error_title
import org.jetbrains.compose.resources.getString
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

// Why: iOS and macOS post the same system notification when a Bible version download ends; a tap opens the versions.
internal class DownloadResultNotifications {
    private val center = UNUserNotificationCenter.currentNotificationCenter()

    suspend fun showComplete(
        versionId: String,
        versionName: String,
    ) {
        // Why: a download that failed before and was resumed leaves its error behind, which the success replaces.
        removeNotifications(listOf(getErrorId(versionId)))
        post(
            identifier = getCompleteId(versionId),
            title = getString(Res.string.notification_complete_title, versionName),
            body = getString(Res.string.notification_complete_message),
        )
    }

    suspend fun showError(
        versionId: String,
        versionName: String,
    ) {
        post(
            identifier = getErrorId(versionId),
            title = getString(Res.string.notification_error_title, versionName),
            body = getString(Res.string.notification_error_message),
        )
    }

    fun remove(versionId: String) {
        removeNotifications(listOf(getCompleteId(versionId), getErrorId(versionId)))
    }

    private fun removeNotifications(identifiers: List<String>) {
        center.removePendingNotificationRequestsWithIdentifiers(identifiers)
        center.removeDeliveredNotificationsWithIdentifiers(identifiers)
    }

    private fun post(
        identifier: String,
        title: String,
        body: String,
    ) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(body)
        }
        val request = UNNotificationRequest.requestWithIdentifier(identifier, content, trigger = null)
        center.addNotificationRequest(request, withCompletionHandler = null)
    }

    private fun getCompleteId(versionId: String): String = "${versionId}$COMPLETE_SUFFIX"

    private fun getErrorId(versionId: String): String = "${versionId}$ERROR_SUFFIX"

    companion object {
        private const val COMPLETE_SUFFIX = "_complete"
        private const val ERROR_SUFFIX = "_error"

        fun isError(notificationId: String): Boolean = notificationId.endsWith(ERROR_SUFFIX)
    }
}

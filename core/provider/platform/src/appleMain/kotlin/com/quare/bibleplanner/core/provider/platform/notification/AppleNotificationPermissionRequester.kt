package com.quare.bibleplanner.core.provider.platform.notification

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatus
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

internal class AppleNotificationPermissionRequester : NotificationPermissionRequester {
    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val promptableStatuses = setOf(UNAuthorizationStatusNotDetermined, UNAuthorizationStatusDenied)

    // Why: like Android, a refusal still counts, so the request reports it and the app can point to the settings.
    override suspend fun canPrompt(): Boolean = loadAuthorizationStatus() in promptableStatuses

    /*
     * Why: iOS and macOS show their prompt only once, so after a refusal only the system settings turn notifications
     * on; the request then reports a permanent denial, as Android does once it stops showing its own prompt.
     */
    override suspend fun request(): NotificationPermissionPromptResult {
        if (loadAuthorizationStatus() == UNAuthorizationStatusDenied) {
            return NotificationPermissionPromptResult.PERMANENTLY_DENIED
        }
        return suspendCancellableCoroutine { continuation ->
            center.requestAuthorizationWithOptions(
                UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
            ) { isGranted, _ ->
                val result = if (isGranted) {
                    NotificationPermissionPromptResult.GRANTED
                } else {
                    NotificationPermissionPromptResult.DENIED
                }
                continuation.resume(result)
            }
        }
    }

    private suspend fun loadAuthorizationStatus(): UNAuthorizationStatus = suspendCancellableCoroutine { continuation ->
        center.getNotificationSettingsWithCompletionHandler { settings ->
            continuation.resume(settings?.authorizationStatus ?: UNAuthorizationStatusNotDetermined)
        }
    }
}

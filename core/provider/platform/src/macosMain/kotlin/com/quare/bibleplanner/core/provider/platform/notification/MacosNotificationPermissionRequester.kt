package com.quare.bibleplanner.core.provider.platform.notification

// Why: the macOS app posts no notification yet, so it never asks for the permission, as the desktop app doesn't.
internal class MacosNotificationPermissionRequester : NotificationPermissionRequester {
    override suspend fun canPrompt(): Boolean = false

    override suspend fun request(): NotificationPermissionPromptResult = NotificationPermissionPromptResult.DENIED
}

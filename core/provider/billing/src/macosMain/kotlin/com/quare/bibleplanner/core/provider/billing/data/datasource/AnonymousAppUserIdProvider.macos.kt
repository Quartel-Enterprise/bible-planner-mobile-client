package com.quare.bibleplanner.core.provider.billing.data.datasource

import platform.Foundation.NSUserDefaults
import kotlin.uuid.Uuid

internal actual class AnonymousAppUserIdProvider : GetAnonymousAppUserId {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual override fun invoke(): String =
        defaults.stringForKey(ANONYMOUS_APP_USER_ID_KEY) ?: createAnonymousAppUserId()

    private fun createAnonymousAppUserId(): String {
        val appUserId = ANONYMOUS_PREFIX + Uuid.random().toHexString()
        defaults.setObject(appUserId, forKey = ANONYMOUS_APP_USER_ID_KEY)
        return appUserId
    }

    private companion object {
        const val ANONYMOUS_APP_USER_ID_KEY = "rc_anonymous_app_user_id"
        const val ANONYMOUS_PREFIX = $$"$RCAnonymousID:"
    }
}

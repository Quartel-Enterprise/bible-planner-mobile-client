package com.quare.bibleplanner.core.provider.analytics

import platform.Foundation.NSUserDefaults
import kotlin.uuid.Uuid

internal actual class ClientIdProvider {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun getClientId(): String = defaults.stringForKey(CLIENT_ID_KEY) ?: createClientId()

    private fun createClientId(): String = Uuid.random().toString().also { clientId ->
        defaults.setObject(clientId, forKey = CLIENT_ID_KEY)
    }

    private companion object {
        const val CLIENT_ID_KEY = "ga_client_id"
    }
}

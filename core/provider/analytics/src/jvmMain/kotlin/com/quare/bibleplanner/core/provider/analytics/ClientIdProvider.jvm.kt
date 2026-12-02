package com.quare.bibleplanner.core.provider.analytics

import java.util.prefs.Preferences
import kotlin.uuid.Uuid

internal actual class ClientIdProvider {
    private val preferences = Preferences.userRoot().node(PREFERENCES_NODE)

    actual fun getClientId(): String = preferences.get(CLIENT_ID_KEY, null) ?: createClientId()

    private fun createClientId(): String = Uuid.random().toString().also { clientId ->
        preferences.put(CLIENT_ID_KEY, clientId)
    }

    companion object {
        private const val PREFERENCES_NODE = "com/quare/bibleplanner/analytics"
        private const val CLIENT_ID_KEY = "ga_client_id"
    }
}

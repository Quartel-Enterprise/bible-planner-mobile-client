package com.quare.bibleplanner.core.provider.analytics

import java.util.prefs.Preferences
import kotlin.uuid.Uuid

// Why: the Measurement Protocol needs one client id per install, kept in Java's preferences.
internal class ClientIdProvider {
    private val preferences = Preferences.userRoot().node(PREFERENCES_NODE)

    fun getClientId(): String = preferences.get(CLIENT_ID_KEY, null) ?: createClientId()

    private fun createClientId(): String = Uuid.random().toString().also { clientId ->
        preferences.put(CLIENT_ID_KEY, clientId)
    }

    companion object {
        private const val PREFERENCES_NODE = "com/quare/bibleplanner/analytics"
        private const val CLIENT_ID_KEY = "ga_client_id"
    }
}

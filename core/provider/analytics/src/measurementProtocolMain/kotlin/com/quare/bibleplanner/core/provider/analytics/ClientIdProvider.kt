package com.quare.bibleplanner.core.provider.analytics

// Why: the Measurement Protocol needs one client id per install, kept where each platform keeps its preferences.
internal expect class ClientIdProvider() {
    fun getClientId(): String
}

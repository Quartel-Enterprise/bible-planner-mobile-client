package com.quare.bibleplanner.bridge

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.navigationSavedStateConfiguration
import kotlinx.browser.sessionStorage
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/*
 * Why: a web sign-in sends the page to the provider's OAuth page, and the page comes back as a new one that would start
 * on the main screen, losing what opened the login sheet (the paywall a logged out purchase came from). The login sheet
 * saves the back stack before the page leaves, and the navigation host restores it once on the next load, login sheet
 * included: its ViewModel pops it as soon as the session is back, and keeps it open for another try when it isn't.
 * Kept out of the @JsExport files, so it stays out of the library's exports.
 */
internal object SignInReturnStack {
    private const val KEY = "biblePlannerSignInReturnStack"

    private val serializer = ListSerializer(PolymorphicSerializer(NavKey::class))

    private val json = Json { serializersModule = navigationSavedStateConfiguration.serializersModule }

    // Why: a route the saved state module doesn't know can't be saved; the page then comes back on the main screen.
    fun save(routes: List<NavKey>) {
        runCatching { json.encodeToString(serializer, routes) }
            .onSuccess { encoded -> sessionStorage.setItem(KEY, encoded) }
    }

    fun clear() {
        sessionStorage.removeItem(KEY)
    }

    // Why: read once, so a later reload of the same tab starts on the main screen again.
    fun take(): List<NavKey> {
        val encoded = sessionStorage.getItem(KEY) ?: return emptyList()
        clear()
        return runCatching { json.decodeFromString(serializer, encoded) }.getOrDefault(emptyList())
    }
}

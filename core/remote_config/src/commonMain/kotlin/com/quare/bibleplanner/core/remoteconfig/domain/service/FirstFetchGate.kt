package com.quare.bibleplanner.core.remoteconfig.domain.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the first fetch can hang on a captive portal or a stalled connection until the SDK's own fetch timeout, so
 * reads stop waiting for it after a while, as the iOS app's do, and serve cached or default values. Firebase's config
 * update listener only fires for server-side changes, so the listeners hear about the first fetch from here, and a
 * screen that read before it landed gets the fetched values.
 */
internal class FirstFetchGate(
    private val timeout: Duration = 5.seconds,
) {
    private val isFetched = CompletableDeferred<Unit>()
    private val listeners = MutableStateFlow(emptyList<() -> Unit>())

    // Why: once a read gave up, later ones don't wait, or a use case reading several keys waits once per key.
    @Volatile
    private var hasTimedOut = false

    suspend fun awaitFirstFetch() {
        if (hasTimedOut) return
        if (withTimeoutOrNull(timeout) { isFetched.await() } == null) {
            hasTimedOut = true
        }
    }

    fun addListener(listener: () -> Unit) {
        if (isFetched.isCompleted) return
        listeners.update { current -> current + listener }
    }

    fun removeListener(listener: () -> Unit) {
        listeners.update { current -> current.filterNot { registered -> registered === listener } }
    }

    fun completeFirstFetch() {
        if (isFetched.complete(Unit)) {
            listeners.value.forEach { listener -> listener() }
        }
    }
}

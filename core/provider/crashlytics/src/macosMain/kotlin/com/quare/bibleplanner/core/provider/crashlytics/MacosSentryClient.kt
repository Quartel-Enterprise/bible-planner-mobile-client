package com.quare.bibleplanner.core.provider.crashlytics

import io.sentry.kotlin.multiplatform.Sentry

// Why: sentry-kotlin-multiplatform; the macosApp target links the Sentry Cocoa SDK it calls into.
internal object MacosSentryClient : SentryClient {
    override fun start(
        dsn: String,
        release: String,
    ) {
        Sentry.init { options ->
            options.dsn = dsn
            options.release = release
            /*
             * Why: main-thread stalls (a big import, Room or DataStore work) would send "App Hanging" events to the
             * Sentry project the desktop app shares, using up its quota; the JVM app reports nothing like them.
             */
            options.enableAppHangTracking = false
            // Why: keeps the JVM app's isAttachServerName = false promise; no event names the user's Mac.
            options.beforeSend = { event -> event.apply { serverName = null } }
        }
    }

    override fun close() {
        Sentry.close()
    }

    override fun captureException(throwable: Throwable) {
        Sentry.captureException(throwable)
    }
}

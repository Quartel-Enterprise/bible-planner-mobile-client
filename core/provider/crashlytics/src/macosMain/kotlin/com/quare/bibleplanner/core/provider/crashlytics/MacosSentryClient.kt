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
        }
    }

    override fun close() {
        Sentry.close()
    }

    override fun captureException(throwable: Throwable) {
        Sentry.captureException(throwable)
    }
}

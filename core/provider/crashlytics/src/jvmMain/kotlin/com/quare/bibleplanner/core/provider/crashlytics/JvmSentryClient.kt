package com.quare.bibleplanner.core.provider.crashlytics

import io.sentry.Sentry

internal object JvmSentryClient : SentryClient {
    override fun start(
        dsn: String,
        release: String,
    ) {
        Sentry.init { options ->
            options.dsn = dsn
            options.release = release
            options.isAttachServerName = false
        }
    }

    override fun close() {
        Sentry.close()
    }

    override fun captureException(throwable: Throwable) {
        Sentry.captureException(throwable)
    }
}

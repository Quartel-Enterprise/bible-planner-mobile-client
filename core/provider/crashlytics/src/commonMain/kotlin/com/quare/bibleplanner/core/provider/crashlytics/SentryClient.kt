package com.quare.bibleplanner.core.provider.crashlytics

// Why: the desktop has Sentry's Java SDK and the Mac sentry-kotlin-multiplatform; one reporter drives both.
internal interface SentryClient {
    fun start(
        dsn: String,
        release: String,
    )

    fun close()

    fun captureException(throwable: Throwable)
}

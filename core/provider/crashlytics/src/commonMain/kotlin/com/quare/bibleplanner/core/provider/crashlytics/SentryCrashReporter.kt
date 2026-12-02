package com.quare.bibleplanner.core.provider.crashlytics

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

/*
 * Why: Firebase Crashlytics has no JVM SDK, and the Mac app has no GoogleService-Info.plist, so the desktop and Mac
 * apps report to the same Sentry project, with the same SENTRY_DSN, each under its own release name. Without a DSN,
 * as in CI, Sentry never starts. Nothing is logged here: in a release build CrashReporterLogWriter forwards every
 * logged exception to this reporter, which logging again would loop, and the log has it already.
 */
internal class SentryCrashReporter(
    private val sentryClient: SentryClient,
    private val sentryDsn: String,
    private val releasePackage: String,
    private val appVersion: String,
) : CrashReporter {
    override fun setCollectionEnabled(enabled: Boolean) {
        if (enabled) startSentry() else sentryClient.close()
    }

    override fun recordException(throwable: Throwable) {
        sentryClient.captureException(throwable)
    }

    private fun startSentry() {
        if (sentryDsn.isBlank()) return
        sentryClient.start(
            dsn = sentryDsn,
            release = "$releasePackage@$appVersion",
        )
    }
}

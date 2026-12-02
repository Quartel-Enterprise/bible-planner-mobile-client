package com.quare.bibleplanner.core.provider.crashlytics

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import io.sentry.kotlin.multiplatform.Sentry

/*
 * Why: Firebase Crashlytics needs a GoogleService-Info.plist the Mac app doesn't have, so the Mac reports to the
 * desktop app's Sentry project, with the same SENTRY_DSN, under its own release name. Without a DSN, as in CI, it
 * never starts. Nothing is logged here: in a release build CrashReporterLogWriter forwards every logged exception to
 * this reporter, which logging again would loop, and the log has it already.
 */
internal class MacosCrashReporter(
    private val sentryDsn: String,
    private val appVersion: String,
) : CrashReporter {
    override fun setCollectionEnabled(enabled: Boolean) {
        if (enabled) startSentry() else Sentry.close()
    }

    override fun recordException(throwable: Throwable) {
        Sentry.captureException(throwable)
    }

    private fun startSentry() {
        if (sentryDsn.isBlank()) return
        Sentry.init { options ->
            options.dsn = sentryDsn
            options.release = "$RELEASE_PACKAGE@$appVersion"
        }
    }

    private companion object {
        const val RELEASE_PACKAGE = "com.quare.bibleplanner.macos"
    }
}

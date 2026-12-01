package com.quare.bibleplanner.core.provider.crashlytics

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

/*
 * Why: the macOS app doesn't ship Crashlytics yet. Nothing is logged here: in a release build CrashReporterLogWriter
 * forwards every logged exception to this reporter, which logging again would loop, and the log has it already.
 */
internal class MacosCrashReporter : CrashReporter {
    override fun setCollectionEnabled(enabled: Boolean) {}

    override fun recordException(throwable: Throwable) {}
}

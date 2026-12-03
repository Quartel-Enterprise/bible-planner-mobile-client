package com.quare.bibleplanner.core.provider.crashlytics

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

// Why: the web, the JVM (tests and tools only) and a Mac build with no GoogleService-Info.plist have no crash reporting SDK, so their reports go nowhere.
object SilentCrashReporter : CrashReporter {
    override fun setCollectionEnabled(enabled: Boolean) {}

    override fun recordException(throwable: Throwable) {}
}

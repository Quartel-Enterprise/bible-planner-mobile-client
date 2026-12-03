package com.quare.bibleplanner.core.provider.crashlytics

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

/*
 * Why: the web and the JVM (tests and tools only) don't ship a crash reporting SDK, and the Mac app only configures
 * Firebase when its build has a GoogleService-Info.plist, so their reports go nowhere otherwise.
 */
object SilentCrashReporter : CrashReporter {
    override fun setCollectionEnabled(enabled: Boolean) {}

    override fun recordException(throwable: Throwable) {}
}

package com.quare.bibleplanner

import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

// Why: the Mac app's reporter when its build has no GoogleService-Info.plist, so Firebase was never configured.
internal object DisabledCrashReporter : CrashReporter {
    override fun setCollectionEnabled(enabled: Boolean) {
        // Why: empty on purpose; Firebase was never configured, so there is nothing to turn on.
    }

    override fun recordException(throwable: Throwable) {
        // Why: empty on purpose; with no Crashlytics, the log is the only record of it.
    }
}

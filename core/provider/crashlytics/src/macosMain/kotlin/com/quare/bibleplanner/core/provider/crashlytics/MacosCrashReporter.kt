package com.quare.bibleplanner.core.provider.crashlytics

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter

// Why: the macOS app doesn't ship Crashlytics yet, so a recorded exception only reaches the log.
internal class MacosCrashReporter : CrashReporter {
    override fun setCollectionEnabled(enabled: Boolean) {}

    override fun recordException(throwable: Throwable) {
        Logger.e(throwable) { "Recorded exception" }
    }
}

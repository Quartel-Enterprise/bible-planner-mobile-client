package com.quare.bibleplanner.core.provider.crashlytics

// Why: empty on purpose; Sentry.init (MacosCrashReporter) installs the hook for unhandled Kotlin exceptions itself.
internal actual fun configureUnhandledExceptionReporting() {}

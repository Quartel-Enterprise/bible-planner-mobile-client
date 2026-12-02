package com.quare.bibleplanner.core.provider.crashlytics.di

import com.quare.bibleplanner.core.provider.crashlytics.MacosSentryClient
import org.koin.core.module.Module

internal actual val platformCrashlyticsModule: Module = createSentryCrashReporterModule(
    sentryClient = MacosSentryClient,
    releasePackage = "com.quare.bibleplanner.macos",
)

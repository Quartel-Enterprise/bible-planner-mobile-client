package com.quare.bibleplanner.core.provider.crashlytics.di

import com.quare.bibleplanner.core.provider.crashlytics.JvmSentryClient
import org.koin.core.module.Module

internal actual val platformCrashlyticsModule: Module = createSentryCrashReporterModule(
    sentryClient = JvmSentryClient,
    releasePackage = "com.quare.bibleplanner",
)

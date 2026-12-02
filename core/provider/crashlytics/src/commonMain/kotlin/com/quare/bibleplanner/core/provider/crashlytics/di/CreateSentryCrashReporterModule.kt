package com.quare.bibleplanner.core.provider.crashlytics.di

import com.quare.bibleplanner.core.provider.crashlytics.SentryClient
import com.quare.bibleplanner.core.provider.crashlytics.SentryCrashReporter
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.crashlytics.generated.CrashlyticsBuildKonfig
import org.koin.core.module.Module
import org.koin.dsl.module

internal fun createSentryCrashReporterModule(
    sentryClient: SentryClient,
    releasePackage: String,
): Module = module {
    single<CrashReporter> {
        SentryCrashReporter(
            sentryClient = sentryClient,
            sentryDsn = CrashlyticsBuildKonfig.SENTRY_DSN,
            releasePackage = releasePackage,
            appVersion = CrashlyticsBuildKonfig.APP_VERSION,
        )
    }
}

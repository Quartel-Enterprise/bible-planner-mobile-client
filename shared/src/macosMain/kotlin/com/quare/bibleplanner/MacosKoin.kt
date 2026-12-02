package com.quare.bibleplanner

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.language.di.appleLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigDataSource
import com.quare.bibleplanner.di.initializeInProcessKoin
import com.quare.bibleplanner.feature.applanguage.di.appleAppLanguageModule
import com.quare.bibleplanner.feature.login.di.appleLoginModule
import com.quare.bibleplanner.migration.importDesktopAppDataOnce
import com.quare.bibleplanner.notification.MacosBibleVersionDownloadNotifier
import com.quare.bibleplanner.review.AppleReviewRequester
import com.quare.bibleplanner.review.createAppleReviewModule
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.experimental.ExperimentalNativeApi

/*
 * Why: the macOS app starts Koin before its first window. Of what the iOS app hands in from Swift, StoreKit's review
 * prompt and the Firebase Crashlytics, Analytics and Remote Config services have a macOS version; the AdMob modules
 * bind their desktop fallbacks. The Firebase services are null when the build has no GoogleService-Info.plist, as in a
 * fresh checkout: crash reporting then stays off, as in a debug build, events go nowhere, and remote config keeps the
 * Supabase proxy that :core:remote_config binds for the desktop. A second call is ignored.
 */
@OptIn(ExperimentalNativeApi::class)
fun initializeKoinForMacos(
    reviewRequester: AppleReviewRequester,
    crashReporter: CrashReporter?,
    analyticsService: AnalyticsService?,
    remoteConfigDataSource: RemoteConfigDataSource?,
) {
    if (KoinPlatform.getKoinOrNull() != null) return
    // Why: before Koin, so Room, DataStore and the ids open what the desktop app left.
    var importFailure: Throwable? = null
    importDesktopAppDataOnce(onUnexpectedFailure = { failure -> importFailure = failure })
    initializeInProcessKoin(
        platformModules = listOf(
            appleAppLanguageModule,
            appleLanguageProviderModule,
            appleLoginModule,
            languageProviderModule,
            createAppleReviewModule(reviewRequester),
            module {
                single<CrashReporter> { crashReporter ?: DisabledCrashReporter }
                single<AnalyticsService> { analyticsService ?: SilentAnalyticsService }
                // Why: replaces the proxy's binding, since these modules load after :core:remote_config's.
                remoteConfigDataSource?.let { dataSource -> single<RemoteConfigDataSource> { dataSource } }
            },
        ),
        databaseBuilder = ::getDatabaseBuilder,
        isDebug = Platform.isDebugBinary || crashReporter == null,
        downloadNotifierModule = module {
            singleOf(::MacosBibleVersionDownloadNotifier).bind<BibleVersionDownloadNotifier>()
        },
    )
    // Why: crash reporting starts with Koin, after the import, so the import's failure is reported only now.
    importFailure?.let(KoinPlatform.getKoin().get<CrashReporter>()::recordException)
}

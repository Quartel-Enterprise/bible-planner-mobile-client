package com.quare.bibleplanner

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.crashlytics.SilentCrashReporter
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.language.di.appleLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.remoteconfig.di.remoteConfigProxyModule
import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigDataSource
import com.quare.bibleplanner.di.initializeInProcessKoin
import com.quare.bibleplanner.feature.applanguage.di.appleAppLanguageModule
import com.quare.bibleplanner.feature.login.di.appleLoginModule
import com.quare.bibleplanner.migration.importDesktopAppDataOnce
import com.quare.bibleplanner.notification.MacosBibleVersionDownloadNotifier
import com.quare.bibleplanner.review.AppleReviewRequester
import com.quare.bibleplanner.review.createAppleReviewModule
import com.quare.bibleplanner.storescreenshots.createStoreScreenshotsModules
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.experimental.ExperimentalNativeApi

/*
 * Why: the macOS app starts Koin before its first window. Of what the iOS app hands in from Swift, StoreKit's review
 * prompt and the Firebase Crashlytics, Analytics and Remote Config services have a macOS version; the AdMob modules
 * bind their desktop fallbacks. The Firebase services are null when the build has no GoogleService-Info.plist, as in a
 * fresh checkout: crash reporting then stays off, as in a debug build, events go nowhere, and remote config is read
 * from the Supabase proxy, as on desktop. A second call is ignored. A Debug build's App Store capture launch
 * (StoreScreenshots.prepare first) runs on the seed's database, DataStore and fake Supabase instead.
 */
@OptIn(ExperimentalNativeApi::class)
fun initializeKoinForMacos(
    reviewRequester: AppleReviewRequester,
    crashReporter: CrashReporter?,
    analyticsService: AnalyticsService?,
    remoteConfigDataSource: RemoteConfigDataSource?,
) {
    if (KoinPlatform.getKoinOrNull() != null) return
    val storeScreenshotsModules = createStoreScreenshotsModules()
    var importFailure: Throwable? = null
    /*
     * Why: before Koin, so Room, DataStore and the ids open what the desktop app left. A capture launch runs on the
     * seed's own files, so it leaves the real ones and the import's launch count alone.
     */
    if (storeScreenshotsModules.isEmpty()) {
        importDesktopAppDataOnce(onUnexpectedFailure = { failure -> importFailure = failure })
    }
    initializeInProcessKoin(
        platformModules = listOf(
            appleAppLanguageModule,
            appleLanguageProviderModule,
            appleLoginModule,
            languageProviderModule,
            createAppleReviewModule(reviewRequester),
            module {
                single<CrashReporter> { crashReporter ?: SilentCrashReporter }
                single<AnalyticsService> { analyticsService ?: SilentAnalyticsService }
            },
            remoteConfigDataSource?.let { dataSource ->
                module { single<RemoteConfigDataSource> { dataSource } }
            } ?: remoteConfigProxyModule,
        ),
        databaseBuilder = ::getDatabaseBuilder,
        isDebug = Platform.isDebugBinary || crashReporter == null,
        downloadNotifierModule = module {
            singleOf(::MacosBibleVersionDownloadNotifier).bind<BibleVersionDownloadNotifier>()
        },
        overrideModules = storeScreenshotsModules,
    )
    // Why: crash reporting starts with Koin, after the import, so the import's failure is reported only now.
    importFailure?.let(KoinPlatform.getKoin().get<CrashReporter>()::recordException)
}

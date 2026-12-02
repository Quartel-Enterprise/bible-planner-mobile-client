package com.quare.bibleplanner

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.language.di.appleLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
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
 * Why: the macOS app starts Koin before its first window. Of what the iOS app hands in from Swift, only StoreKit's
 * review prompt has a macOS version yet; Firebase and AdMob modules bind their desktop fallbacks. A second call is
 * ignored.
 */
@OptIn(ExperimentalNativeApi::class)
fun initializeKoinForMacos(reviewRequester: AppleReviewRequester) {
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
        ),
        databaseBuilder = ::getDatabaseBuilder,
        isDebug = Platform.isDebugBinary,
        downloadNotifierModule = module {
            singleOf(::MacosBibleVersionDownloadNotifier).bind<BibleVersionDownloadNotifier>()
        },
    )
    // Why: Sentry starts with Koin, after the import, so the import's failure is reported only now.
    importFailure?.let(KoinPlatform.getKoin().get<CrashReporter>()::recordException)
}

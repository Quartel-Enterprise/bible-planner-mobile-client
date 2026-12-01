package com.quare.bibleplanner

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.provider.crashlytics.configure
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.language.di.macosLanguageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.di.initializeKoin
import com.quare.bibleplanner.feature.applanguage.di.macosAppLanguageModule
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloader
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloaderFacade
import com.quare.bibleplanner.feature.login.di.macosLoginModule
import com.quare.bibleplanner.notification.SilentBibleVersionDownloadNotifier
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.experimental.ExperimentalNativeApi

/*
 * Why: the macOS app starts Koin before its first window. What the iOS app hands in from Swift (Firebase, AdMob,
 * StoreKit) has no macOS version yet, so each module binds its desktop fallback, and a second call is ignored.
 */
@OptIn(ExperimentalNativeApi::class)
fun initializeKoinForMacos() {
    if (KoinPlatform.getKoinOrNull() != null) return
    initializeKoin(
        platformModules = listOf(
            macosAppLanguageModule,
            macosLanguageProviderModule,
            macosLoginModule,
            languageProviderModule,
            module {
                single { getDatabaseBuilder() }
                singleOf(::SilentBibleVersionDownloadNotifier).bind<BibleVersionDownloadNotifier>()
                singleOf(::InProcessBibleVersionDownloader)
                singleOf(::InProcessBibleVersionDownloaderFacade).bind<BibleVersionDownloaderFacade>()
            },
        ),
    )
    KoinPlatform.getKoin().get<CrashReporter>().configure(isDebug = Platform.isDebugBinary)
}

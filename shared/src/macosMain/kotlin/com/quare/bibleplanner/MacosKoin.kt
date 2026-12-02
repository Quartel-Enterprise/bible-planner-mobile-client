package com.quare.bibleplanner

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.provider.language.di.appleLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.di.initializeInProcessKoin
import com.quare.bibleplanner.feature.applanguage.di.appleAppLanguageModule
import com.quare.bibleplanner.feature.login.di.macosLoginModule
import com.quare.bibleplanner.notification.MacosBibleVersionDownloadNotifier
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
    initializeInProcessKoin(
        platformModules = listOf(
            appleAppLanguageModule,
            appleLanguageProviderModule,
            macosLoginModule,
            languageProviderModule,
        ),
        databaseBuilder = ::getDatabaseBuilder,
        isDebug = Platform.isDebugBinary,
        downloadNotifierModule = module {
            singleOf(::MacosBibleVersionDownloadNotifier).bind<BibleVersionDownloadNotifier>()
        },
    )
}

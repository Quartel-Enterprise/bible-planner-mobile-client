package com.quare.bibleplanner.di

import androidx.room3.RoomDatabase
import com.quare.bibleplanner.AppViewModel
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.provider.crashlytics.configure
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.koin.commonKoinInitializer
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.domain.usecase.InitializeAppContent
import com.quare.bibleplanner.domain.usecase.impl.InitializeAppContentUseCase
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloader
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloaderFacade
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ObserveSelectedVersionUseCase
import com.quare.bibleplanner.notification.SilentBibleVersionDownloadNotifier
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

private val appModule = module {
    factoryOf(::ObserveSelectedVersionUseCase)
    factoryOf(::InitializeAppContentUseCase).bind<InitializeAppContent>()
    viewModelOf(::AppViewModel)
}

fun initializeKoin(
    platformModules: List<Module>,
    config: (KoinApplication.() -> Unit)? = null,
) {
    commonKoinInitializer(
        platformModules = listOf(appModule) + platformModules,
        config = config,
    )
}

/*
 * Why: the web and the macOS app start the same graph around their own platform modules: Bible versions download in
 * process, with no system notification for them unless the platform brings its notifier (the macOS app posts one when
 * a download ends), and crash reports follow the build type. The override modules come last, so they replace any of
 * these: the App Store captures' seed swaps the database, as on iOS.
 */
fun initializeInProcessKoin(
    platformModules: List<Module>,
    databaseBuilder: () -> RoomDatabase.Builder<AppDatabase>,
    isDebug: Boolean,
    downloadNotifierModule: Module = module {
        singleOf(::SilentBibleVersionDownloadNotifier).bind<BibleVersionDownloadNotifier>()
    },
    overrideModules: List<Module> = emptyList(),
) {
    initializeKoin(
        platformModules = platformModules + downloadNotifierModule + module {
            single { databaseBuilder() }
            singleOf(::InProcessBibleVersionDownloader)
            singleOf(::InProcessBibleVersionDownloaderFacade).bind<BibleVersionDownloaderFacade>()
        } + overrideModules,
    )
    KoinPlatform.getKoin().get<CrashReporter>().configure(isDebug = isDebug)
}

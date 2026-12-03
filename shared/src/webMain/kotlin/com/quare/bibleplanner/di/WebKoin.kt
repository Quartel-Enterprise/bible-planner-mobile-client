package com.quare.bibleplanner.di

import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.language.di.webLanguageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.utils.isDebugBuild
import com.quare.bibleplanner.feature.applanguage.di.webAppLanguageModule
import com.quare.bibleplanner.feature.login.di.webLoginModule
import org.koin.core.module.Module
import org.koin.mp.KoinPlatform

/*
 * Why: the Compose web app (wasmJs) and the React app's JS library (js) start the same graph. A second call is
 * ignored, so each React screen can make sure Koin runs before it builds its ViewModel. The README image's capture
 * starts it first, with the seed's overrides (startStoreScreenshots).
 */
fun initializeKoinForWeb(overrideModules: List<Module> = emptyList()) {
    if (KoinPlatform.getKoinOrNull() != null) return
    initializeInProcessKoin(
        platformModules = listOf(
            webAppLanguageModule,
            webLanguageProviderModule,
            webLoginModule,
            languageProviderModule,
        ),
        databaseBuilder = ::getDatabaseBuilder,
        isDebug = isDebugBuild(),
        overrideModules = overrideModules,
    )
}

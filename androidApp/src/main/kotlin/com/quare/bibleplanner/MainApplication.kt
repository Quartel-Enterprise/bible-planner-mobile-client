package com.quare.bibleplanner

import android.app.Application
import androidx.work.Configuration
import com.quare.bibleplanner.core.provider.billing.configureRevenueCat
import com.quare.bibleplanner.core.provider.crashlytics.configure
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.utils.isDebuggable
import com.quare.bibleplanner.di.androidAppModule
import com.quare.bibleplanner.di.androidPlatformModules
import com.quare.bibleplanner.di.initializeKoin
import org.koin.android.ext.koin.androidContext
import org.koin.mp.KoinPlatform

class MainApplication :
    Application(),
    Configuration.Provider {
    override val workManagerConfiguration: Configuration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        // Why: RevenueCat is configured before Koin starts, so this can't inject IsDebugBuild.
        val isDebug = isDebuggable()
        configureRevenueCat(isDebug = isDebug)

        val context = this@MainApplication
        initializeKoin(
            config = {
                androidContext(context)
            },
            platformModules = androidPlatformModules + androidAppModule,
        )
        KoinPlatform.getKoin().get<CrashReporter>().configure(isDebug = isDebug)
    }
}

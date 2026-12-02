package com.quare.bibleplanner.core.remoteconfig.di

import android.content.pm.ApplicationInfo
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.quare.bibleplanner.core.remoteconfig.domain.service.AndroidRemoteConfigService
import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigDataSource
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

internal actual val platFormRemoteConfigModule: Module = module {
    single<FirebaseRemoteConfig> {
        FirebaseRemoteConfig.getInstance()
    }
    single {
        AndroidRemoteConfigService(
            firebaseRemoteConfig = get(),
            // Why: :core:provider:platform's IsDebugBuild depends on this module through analytics.
            isDebugBuild = androidContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0,
        )
    }.bind<RemoteConfigDataSource>()
}

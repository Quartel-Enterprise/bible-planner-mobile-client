package com.quare.bibleplanner.core.remoteconfig.di

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.quare.bibleplanner.core.remoteconfig.domain.service.AndroidRemoteConfigService
import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigDataSource
import com.quare.bibleplanner.core.utils.IsDebugBuild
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
            isDebugBuild = get<IsDebugBuild>()(),
        )
    }.bind<RemoteConfigDataSource>()
}

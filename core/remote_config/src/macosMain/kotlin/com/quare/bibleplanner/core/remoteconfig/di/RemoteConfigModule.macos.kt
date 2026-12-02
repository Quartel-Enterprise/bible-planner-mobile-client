package com.quare.bibleplanner.core.remoteconfig.di

import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platFormRemoteConfigModule: Module = module {
    /*
     * Why: empty on purpose; initializeKoinForMacos binds the Swift IosRemoteConfigService, or
     * remoteConfigProxyModule when the build has no Firebase.
     */
}

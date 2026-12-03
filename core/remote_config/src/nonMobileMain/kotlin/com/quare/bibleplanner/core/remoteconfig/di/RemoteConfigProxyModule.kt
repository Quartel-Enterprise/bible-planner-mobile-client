package com.quare.bibleplanner.core.remoteconfig.di

import com.quare.bibleplanner.core.remoteconfig.data.datasource.RemoteConfigProxyClient
import com.quare.bibleplanner.core.remoteconfig.data.datasource.SupabaseRemoteConfigProxyClient
import com.quare.bibleplanner.core.remoteconfig.domain.service.DesktopRemoteConfigService
import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigDataSource
import com.quare.bibleplanner.core.utils.ioDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/*
 * Why: public so the macOS app can bind it itself, only when its build has no Firebase to read remote config from;
 * desktop and web always bind it.
 */
val remoteConfigProxyModule: Module = module {
    singleOf(::SupabaseRemoteConfigProxyClient).bind<RemoteConfigProxyClient>()
    single {
        DesktopRemoteConfigService(
            proxyClient = get(),
            coroutineScope = CoroutineScope(ioDispatcher + SupervisorJob()),
        )
    }.bind<RemoteConfigDataSource>()
}

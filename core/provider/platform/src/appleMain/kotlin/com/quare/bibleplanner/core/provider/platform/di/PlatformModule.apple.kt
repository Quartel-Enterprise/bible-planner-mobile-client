package com.quare.bibleplanner.core.provider.platform.di

import com.quare.bibleplanner.core.provider.platform.domain.usecase.IsDebugBuild
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

@OptIn(ExperimentalNativeApi::class)
internal actual val platformDebugBuildModule: Module = module {
    factory<IsDebugBuild> { IsDebugBuild { Platform.isDebugBinary } }
}

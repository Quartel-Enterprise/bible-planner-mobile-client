package com.quare.bibleplanner.core.utils.di

import com.quare.bibleplanner.core.utils.IsDebugBuild
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

@OptIn(ExperimentalNativeApi::class)
internal actual val platformDebugBuildModule: Module = module {
    factory<IsDebugBuild> { IsDebugBuild { Platform.isDebugBinary } }
}

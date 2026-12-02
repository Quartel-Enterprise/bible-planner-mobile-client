package com.quare.bibleplanner.core.utils.di

import com.quare.bibleplanner.core.utils.IsDebugBuild
import com.quare.bibleplanner.core.utils.isDebugBuild
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDebugBuildModule: Module = module {
    factory<IsDebugBuild> { IsDebugBuild(::isDebugBuild) }
}

package com.quare.bibleplanner.core.utils.di

import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import org.koin.core.module.Module
import org.koin.dsl.module

val utilsModule = module {
    includes(platformDebugBuildModule)
    single { ApplicationScope() }
}

internal expect val platformDebugBuildModule: Module

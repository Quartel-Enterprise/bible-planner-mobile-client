package com.quare.bibleplanner.core.utils.di

import com.quare.bibleplanner.core.utils.IsDebugBuild
import com.quare.bibleplanner.core.utils.isDebuggable
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDebugBuildModule: Module = module {
    factory<IsDebugBuild> {
        val context = androidContext()
        IsDebugBuild(context::isDebuggable)
    }
}

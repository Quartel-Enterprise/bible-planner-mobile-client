package com.quare.bibleplanner.core.utils.di

import com.quare.bibleplanner.core.utils.IsDebugBuild
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: the JVM target only runs tests and tools, never a shipped build, so it always uses the sandbox keys.
internal actual val platformDebugBuildModule: Module = module {
    single<IsDebugBuild> { IsDebugBuild { true } }
}

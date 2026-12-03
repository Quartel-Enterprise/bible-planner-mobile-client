package com.quare.bibleplanner.core.provider.analytics.di

import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: the JVM target only runs tests and tools; agent-cli binds its own recording service to check events.
internal actual val platformAnalyticsModule: Module = module {
    single<AnalyticsService> { SilentAnalyticsService }
}

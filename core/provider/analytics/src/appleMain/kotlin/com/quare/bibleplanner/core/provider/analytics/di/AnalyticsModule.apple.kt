package com.quare.bibleplanner.core.provider.analytics.di

import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformAnalyticsModule: Module = module {
    // Why: empty on purpose; the iOS and Mac apps bind their Swift IosAnalyticsService when they start Koin.
}

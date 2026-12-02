package com.quare.bibleplanner.core.provider.analytics.di

import com.quare.bibleplanner.core.provider.analytics.ClientIdProvider
import com.quare.bibleplanner.core.provider.analytics.DesktopAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.MeasurementProtocolClient
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.analytics.generated.AnalyticsBuildKonfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

private const val REQUEST_TIMEOUT_MILLIS = 10_000L

// Why: the desktop app and the native macOS app send the same GA4 events, each through its own HTTP engine.
internal fun createMeasurementProtocolAnalyticsModule(createEngine: () -> HttpClientEngine): Module = module {
    singleOf(::ClientIdProvider)
    single {
        MeasurementProtocolClient(
            httpClient = HttpClient(createEngine()) {
                install(HttpTimeout) {
                    requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
                }
            },
            clientIdProvider = get(),
            measurementId = AnalyticsBuildKonfig.GA_MEASUREMENT_ID,
            apiSecret = AnalyticsBuildKonfig.GA_MEASUREMENT_API_SECRET,
        )
    }
    singleOf(::DesktopAnalyticsService).bind<AnalyticsService>()
}

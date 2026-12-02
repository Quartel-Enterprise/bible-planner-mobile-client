package com.quare.bibleplanner.core.provider.analytics.di

import io.ktor.client.engine.darwin.Darwin
import org.koin.core.module.Module

internal actual val platformAnalyticsModule: Module = createMeasurementProtocolAnalyticsModule { Darwin.create() }

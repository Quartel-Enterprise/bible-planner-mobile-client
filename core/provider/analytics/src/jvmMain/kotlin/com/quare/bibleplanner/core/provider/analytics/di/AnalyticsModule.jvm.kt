package com.quare.bibleplanner.core.provider.analytics.di

import io.ktor.client.engine.cio.CIO
import org.koin.core.module.Module

internal actual val platformAnalyticsModule: Module = createMeasurementProtocolAnalyticsModule { CIO.create() }

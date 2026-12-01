package com.quare.bibleplanner.core.provider.analytics

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService

// Why: the macOS app doesn't ship Firebase yet, so its events go nowhere until it does.
internal class MacosAnalyticsService : AnalyticsService {
    override fun setUserProperty(
        name: String,
        value: String?,
    ) {}

    override fun logEvent(
        name: String,
        params: Map<String, Any>,
    ) {}

    override suspend fun getAppInstanceId(): String? = null
}

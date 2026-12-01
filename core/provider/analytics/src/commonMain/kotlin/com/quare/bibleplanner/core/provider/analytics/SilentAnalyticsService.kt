package com.quare.bibleplanner.core.provider.analytics

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService

// Why: the web and the macOS app don't ship Firebase yet, so their events go nowhere until they do.
internal class SilentAnalyticsService : AnalyticsService {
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

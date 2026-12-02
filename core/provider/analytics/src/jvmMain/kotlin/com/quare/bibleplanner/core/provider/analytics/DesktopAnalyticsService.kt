package com.quare.bibleplanner.core.provider.analytics

import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.utils.ioDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

internal class DesktopAnalyticsService(
    private val measurementProtocolClient: MeasurementProtocolClient,
) : AnalyticsService {
    private val coroutineScope = CoroutineScope(ioDispatcher + SupervisorJob())
    private val sessionId = Uuid.random().toString()

    // Why: user properties are set from background collectors while events are logged from the main thread.
    private val userProperties = MutableStateFlow<Map<String, String?>>(emptyMap())

    override fun setUserProperty(
        name: String,
        value: String?,
    ) {
        userProperties.update { properties -> properties + (name to value) }
        send(
            eventName = SESSION_EVENT,
            params = emptyMap(),
        )
    }

    override fun logEvent(
        name: String,
        params: Map<String, Any>,
    ) {
        send(
            eventName = name,
            params = params,
        )
    }

    override suspend fun getAppInstanceId(): String? = null

    private fun send(
        eventName: String,
        params: Map<String, Any>,
    ) {
        val snapshot = userProperties.value
        coroutineScope.launch {
            measurementProtocolClient.send(
                eventName = eventName,
                params = params + mapOf(
                    SESSION_ID_PARAM to sessionId,
                    ENGAGEMENT_TIME_PARAM to ENGAGEMENT_TIME_VALUE,
                ),
                userProperties = snapshot,
            )
        }
    }

    companion object {
        private const val SESSION_EVENT = "desktop_session_start"
        private const val SESSION_ID_PARAM = "session_id"
        private const val ENGAGEMENT_TIME_PARAM = "engagement_time_msec"
        private const val ENGAGEMENT_TIME_VALUE = "1"
    }
}

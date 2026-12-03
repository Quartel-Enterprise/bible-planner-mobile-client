package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlin.time.Clock

/*
 * Why: the seed marks each day read on the date the sample reader read it, so the streak and the plan's progress
 * come out as on a real phone; outside the seed it is the device's clock.
 */
internal class StoreScreenshotsClock : CurrentTimestampProvider {
    var pinnedTimestamp: Long? = null

    override fun getCurrentTimestamp(): Long = pinnedTimestamp ?: getDeviceTimestamp()

    fun getDeviceTimestamp(): Long = Clock.System.now().toEpochMilliseconds()
}

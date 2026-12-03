package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970

/*
 * Why: the seed marks each day read on the date the sample reader read it, so the streak and the plan's progress
 * come out as on a real phone; outside the seed it is the device's clock.
 */
internal class StoreScreenshotsClock : CurrentTimestampProvider {
    var pinnedTimestamp: Long? = null

    override fun getCurrentTimestamp(): Long = pinnedTimestamp ?: getDeviceTimestamp()

    fun getDeviceTimestamp(): Long = (NSDate().timeIntervalSince1970 * MILLIS_PER_SECOND).toLong()

    private companion object {
        const val MILLIS_PER_SECOND = 1_000
    }
}

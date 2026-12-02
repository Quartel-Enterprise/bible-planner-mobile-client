package com.quare.bibleplanner.core.remoteconfig.domain.service

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/*
 * Why: Firebase recommends no minimum fetch interval only while developing, since frequent fetches can be
 * throttled, so release builds fetch at most every 15 minutes, as the iOS app's IosRemoteConfigService does.
 */
internal fun getMinimumFetchInterval(isDebugBuild: Boolean): Duration = if (isDebugBuild) {
    Duration.ZERO
} else {
    15.minutes
}

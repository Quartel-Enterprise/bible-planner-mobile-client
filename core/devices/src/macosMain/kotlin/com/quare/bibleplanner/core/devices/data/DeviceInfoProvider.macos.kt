package com.quare.bibleplanner.core.devices.data

import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.CFBridgingRelease
import platform.SystemConfiguration.SCDynamicStoreCopyComputerName

internal actual class DeviceInfoProvider actual constructor() {
    /*
     * Why: the name the user gave the Mac in System Settings, as iOS reports the device name. The system
     * configuration store answers without a name lookup on the network, and the name is read once.
     */
    @OptIn(ExperimentalForeignApi::class)
    private val computerName: String by lazy {
        (CFBridgingRelease(SCDynamicStoreCopyComputerName(null, null)) as? String)
            ?.takeIf { name -> name.isNotBlank() }
            ?: FALLBACK_NAME
    }

    actual val deviceName: String
        get() = computerName

    // Why: the native app replaces the JVM desktop app on the Mac, so its devices keep the desktop platform.
    actual val platform: String
        get() = PLATFORM_DESKTOP

    actual val formFactor: DeviceFormFactor
        get() = DeviceFormFactor.COMPUTER

    private companion object {
        const val PLATFORM_DESKTOP = "desktop"
        const val FALLBACK_NAME = "Mac"
    }
}

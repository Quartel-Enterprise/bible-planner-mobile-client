package com.quare.bibleplanner.core.devices.data

import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import platform.Foundation.NSHost

internal actual class DeviceInfoProvider actual constructor() {
    // Why: the name the user gave the Mac in System Settings, as iOS reports the device name.
    actual val deviceName: String
        get() = NSHost.currentHost().localizedName?.takeIf { name -> name.isNotBlank() } ?: FALLBACK_NAME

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

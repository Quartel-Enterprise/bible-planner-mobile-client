package com.quare.bibleplanner.core.provider.platform

// Why: the native macOS app takes the JVM desktop app's place on the Mac, so it behaves as the desktop does there.
internal actual fun getPlatform(): Platform = Platform.Desktop.MacOs

package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrCode
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create

/*
 * Why: the PIX QR code lives in the shared Compose resources, so the SwiftUI donation screens draw and share the same
 * image the shared share sends, as Data, instead of keeping a copy in the app's assets.
 */
object NativePixQrImage {
    // Why: Swift calls this from the main actor; without @Throws a resource read failure would terminate the app.
    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    @Throws(Exception::class)
    suspend fun load(): NSData {
        val bytes = PixQrCode.loadImageBytes()
        return bytes.usePinned { pinned ->
            NSData.create(
                bytes = pinned.addressOf(0),
                length = bytes.size.toULong(),
            )
        }
    }
}

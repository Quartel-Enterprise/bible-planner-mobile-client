package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.utils.toNSData
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrCode
import platform.Foundation.NSData

/*
 * Why: the PIX QR code lives in the shared Compose resources, so the SwiftUI donation screens draw and share the same
 * image the shared share sends, as Data, instead of keeping a copy in the app's assets.
 */
object NativePixQrImage {
    // Why: Swift calls this from the main actor; without @Throws a resource read failure would terminate the app.
    @Throws(Exception::class)
    suspend fun load(): NSData = PixQrCode.loadImageBytes().toNSData()
}

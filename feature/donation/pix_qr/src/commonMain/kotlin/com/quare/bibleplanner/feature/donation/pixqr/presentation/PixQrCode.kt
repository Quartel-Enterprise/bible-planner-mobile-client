package com.quare.bibleplanner.feature.donation.pixqr.presentation

import bibleplanner.feature.donation.pix_qr.generated.resources.Res
import com.quare.bibleplanner.core.utils.shareContent

/*
 * Why: the PIX QR code image every UI draws and shares, and the share itself, in one place, so the Compose dialog and
 * the SwiftUI sheet share the same image through the same platform share sheet.
 */
object PixQrCode {
    // Why: Swift calls these from the main actor; without @Throws a resource read failure would terminate the app.
    @Throws(Exception::class)
    suspend fun loadImageBytes(): ByteArray = Res.readBytes(IMAGE_PATH)

    @Throws(Exception::class)
    suspend fun share(message: String) {
        shareContent(message, loadImageBytes())
    }

    private const val IMAGE_PATH = "drawable/qr_code_pix_share.png"
}

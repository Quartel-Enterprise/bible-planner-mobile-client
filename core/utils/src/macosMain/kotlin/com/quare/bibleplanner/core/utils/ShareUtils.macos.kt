package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.AppKit.NSApplication
import platform.AppKit.NSImage
import platform.AppKit.NSSharingServicePicker
import platform.AppKit.NSWindow
import platform.Foundation.NSMakeRect
import platform.Foundation.NSMaxYEdge
import platform.Foundation.NSMinYEdge

actual fun shareContent(
    message: String,
    imageBytes: ByteArray?,
) {
    val image = imageBytes?.let { bytes -> NSImage(data = bytes.toNSData()) }
    showSharingPicker(listOfNotNull(message, image))
}

// Why: a SwiftUI screen that already decoded its image (the PIX QR code) shares it without encoding and decoding again.
fun shareContent(
    message: String,
    image: NSImage,
) {
    showSharingPicker(listOf(message, image))
}

/*
 * Why: the Mac has no share sheet of its own; the sharing picker opens from the top middle of the app's window, so
 * it stays on screen however large the window is, and from the main window when the app isn't the active one.
 */
@OptIn(ExperimentalForeignApi::class)
private fun showSharingPicker(items: List<Any>) {
    val application = NSApplication.sharedApplication
    val window = application.keyWindow
        ?: application.mainWindow
        ?: application.windows.filterIsInstance<NSWindow>().firstOrNull { window -> window.isVisible() }
    val view = window?.contentView ?: return
    val anchor = view.bounds.useContents {
        val top = if (view.isFlipped()) origin.y else origin.y + size.height - 1.0
        NSMakeRect(origin.x + size.width / 2, top, 1.0, 1.0)
    }
    NSSharingServicePicker(items = items).showRelativeToRect(
        rect = anchor,
        ofView = view,
        // Why: below the anchor, which is the larger y in a flipped view.
        preferredEdge = if (view.isFlipped()) NSMaxYEdge else NSMinYEdge,
    )
}

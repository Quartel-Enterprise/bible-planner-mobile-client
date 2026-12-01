package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AppKit.NSApplication
import platform.AppKit.NSImage
import platform.AppKit.NSSharingServicePicker
import platform.Foundation.NSMinYEdge

// Why: the Mac has no share sheet of its own; the sharing picker opens over the key window, as Safari's does.
@OptIn(ExperimentalForeignApi::class)
actual fun shareContent(
    message: String,
    imageBytes: ByteArray?,
) {
    val view = NSApplication.sharedApplication.keyWindow?.contentView ?: return
    val image = imageBytes?.let { bytes -> NSImage(data = bytes.toNSData()) }
    NSSharingServicePicker(items = listOfNotNull(message, image)).showRelativeToRect(
        rect = view.bounds,
        ofView = view,
        preferredEdge = NSMinYEdge,
    )
}

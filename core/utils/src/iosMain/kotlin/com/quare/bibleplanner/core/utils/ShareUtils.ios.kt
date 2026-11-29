package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

actual fun shareContent(
    message: String,
    imageBytes: ByteArray?,
) {
    val image = imageBytes?.let { UIImage.imageWithData(it.toNSData()) }
    presentShareSheet(listOfNotNull(message, image))
}

// Why: a SwiftUI screen that already decoded its image (the PIX QR code) shares it without reading and decoding again.
fun shareContent(
    message: String,
    image: UIImage,
) {
    presentShareSheet(listOf(message, image))
}

@OptIn(ExperimentalForeignApi::class)
private fun presentShareSheet(items: List<Any>) {
    val presenter = findTopViewController() ?: return
    val activityController = UIActivityViewController(items, null)

    // Why: on iPad the share sheet is a popover and UIKit raises an exception when it has no anchor.
    activityController.popoverPresentationController?.let { popover ->
        val view = presenter.view
        popover.sourceView = view
        view.bounds.useContents {
            popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0)
        }
    }

    presenter.presentViewController(
        activityController,
        animated = true,
        completion = null,
    )
}

/*
 * Why: a controller that already presents another one (a native sheet over the Compose root, a dialog) ignores a
 * second present, so the share sheet goes on the topmost presented controller, as topViewController() does in Swift.
 * One that is being dismissed is skipped, because presenting from it would fail too.
 */
private fun findTopViewController(): UIViewController? {
    var top = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (true) {
        val presented = top?.presentedViewController ?: break
        if (presented.isBeingDismissed()) break
        top = presented
    }
    return top
}

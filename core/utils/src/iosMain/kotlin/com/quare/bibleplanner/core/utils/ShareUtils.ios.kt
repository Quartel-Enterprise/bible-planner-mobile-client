package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun shareContent(
    message: String,
    imageBytes: ByteArray?,
) {
    val items = mutableListOf<Any>(message)

    if (imageBytes != null) {
        val nsData = imageBytes.usePinned { pinned ->
            NSData.create(
                bytes = pinned.addressOf(0),
                length = imageBytes.size.toULong(),
            )
        }
        val image = UIImage.imageWithData(nsData)
        if (image != null) {
            items.add(image)
        }
    }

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

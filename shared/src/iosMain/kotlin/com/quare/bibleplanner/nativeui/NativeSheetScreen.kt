package com.quare.bibleplanner.nativeui

import platform.UIKit.UIViewController

/*
 * Why: a route the shared UI draws as a sheet is presented by UIKit over the Compose root instead, so it gets the
 * system sheet (detents, grabber, swipe to dismiss). Compose only says when it shows: Swift presents it from the host
 * and dismisses it, and reports a swipe down to its ViewModel, which pops the route like the Compose sheet's close.
 * A screen without a ViewModel to tell (one Koin failed to build) calls popRoute instead, so its route never stays
 * on the stack behind a sheet that is gone.
 */
interface NativeSheetScreen : NativeScreen {
    fun present(
        host: UIViewController,
        popRoute: () -> Unit,
    )

    fun dismissSheet()
}

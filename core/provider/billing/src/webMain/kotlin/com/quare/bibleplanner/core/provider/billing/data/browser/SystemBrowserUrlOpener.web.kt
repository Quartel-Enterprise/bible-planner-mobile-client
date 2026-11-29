package com.quare.bibleplanner.core.provider.billing.data.browser

import com.quare.bibleplanner.core.provider.billing.domain.usecase.OpenUrl
import kotlinx.browser.window

/*
 * Why: the checkout opens after the paywall's suspending login check, outside the click that asked for it, so a strict
 * popup blocker (Safari) can refuse the new tab and window.open returns null. The checkout then opens in this tab
 * instead, so the purchase can still go through; the entitlement is read again when the user comes back to the app.
 */
internal actual class SystemBrowserUrlOpener : OpenUrl {
    actual override fun invoke(url: String) {
        if (window.open(url, BLANK_TARGET) == null) {
            window.location.assign(url)
        }
    }

    private companion object {
        const val BLANK_TARGET = "_blank"
    }
}

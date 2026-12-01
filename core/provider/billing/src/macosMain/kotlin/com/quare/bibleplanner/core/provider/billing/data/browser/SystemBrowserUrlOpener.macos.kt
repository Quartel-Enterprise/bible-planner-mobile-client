package com.quare.bibleplanner.core.provider.billing.data.browser

import com.quare.bibleplanner.core.provider.billing.domain.model.BillingUnavailableException
import com.quare.bibleplanner.core.provider.billing.domain.usecase.OpenUrl
import platform.AppKit.NSWorkspace
import platform.Foundation.NSURL

internal actual class SystemBrowserUrlOpener : OpenUrl {
    actual override fun invoke(url: String) {
        val checkoutUrl = NSURL.URLWithString(url) ?: throw BillingUnavailableException()
        if (!NSWorkspace.sharedWorkspace.openURL(checkoutUrl)) throw BillingUnavailableException()
    }
}

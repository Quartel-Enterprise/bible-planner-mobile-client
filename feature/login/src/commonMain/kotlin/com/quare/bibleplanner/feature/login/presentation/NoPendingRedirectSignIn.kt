package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

// Why: Android, iOS and the desktop get the sign-in result in the page that started it, so they record nothing.
internal object NoPendingRedirectSignIn : PendingRedirectSignIn {
    override fun save(provider: LoginProvider) {
        // Why: no redirect leaves the page, so there is nothing to bring back.
    }

    override fun take(): LoginProvider? = null
}

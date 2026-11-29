package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import kotlinx.browser.sessionStorage

// Why: sessionStorage outlives the redirect to the provider and back, and stays in the tab that started the sign-in.
internal class WebPendingRedirectSignIn : PendingRedirectSignIn {
    override fun save(provider: LoginProvider) {
        sessionStorage.setItem(PENDING_PROVIDER_KEY, provider.name)
    }

    override fun take(): LoginProvider? {
        val name = sessionStorage.getItem(PENDING_PROVIDER_KEY) ?: return null
        sessionStorage.removeItem(PENDING_PROVIDER_KEY)
        return LoginProvider.entries.firstOrNull { provider -> provider.name == name }
    }

    private companion object {
        const val PENDING_PROVIDER_KEY = "biblePlannerPendingSignInProvider"
    }
}

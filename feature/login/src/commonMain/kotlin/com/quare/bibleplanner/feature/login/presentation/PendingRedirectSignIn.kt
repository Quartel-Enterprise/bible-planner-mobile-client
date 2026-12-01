package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

/*
 * Why: on the web a sign-in sends the page to the provider's OAuth page, which comes back as a new page, so no
 * SocialSignInResult ever reaches the login sheet. The starter records the provider before the page leaves, and the
 * sheet the page restores on its return takes it once, so the session that appears then still counts as that
 * provider's login or sign up.
 */
interface PendingRedirectSignIn {
    fun save(provider: LoginProvider)

    fun take(): LoginProvider?
}

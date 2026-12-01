package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState

/*
 * Why: the mapping of LoginPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun LoginUiState.toJs(): JsLoginState = JsLoginState(
    providers = enabledProviders.map { provider -> provider.key }.toTypedArray(),
    loadingProvider = loadingProvider?.key,
    error = error?.name?.lowercase(),
)

internal fun String.toSocialLoginClickOrNull(): LoginUiEvent.SocialLoginClick? = LoginProvider.entries
    .firstOrNull { provider -> provider.key == this }
    ?.let(LoginUiEvent::SocialLoginClick)

private val LoginProvider.key: String
    get() = name.lowercase()

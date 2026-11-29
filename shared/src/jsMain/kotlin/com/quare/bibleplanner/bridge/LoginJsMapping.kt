package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState
import io.github.jan.supabase.compose.auth.composable.NativeSignInState
import io.github.jan.supabase.serializer.KotlinXSerializer

/*
 * Why: the mapping of LoginPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun LoginUiState.toJs(): JsLoginState = JsLoginState(
    providers = enabledProviders.map { provider -> provider.key }.toTypedArray(),
    loadingProvider = loadingProvider?.key,
    error = error?.name?.lowercase(),
)

/*
 * Why: the click event carries a compose-auth NativeSignInState, which only a composition remembers on the other
 * platforms. The web's sign-in starter never reads it (it redirects to the provider's OAuth page instead), so a fresh,
 * never started state stands in for it.
 */
internal fun String.toSocialLoginClickOrNull(): LoginUiEvent.SocialLoginClick? {
    val provider = LoginProvider.entries.firstOrNull { provider -> provider.key == this } ?: return null
    return LoginUiEvent.SocialLoginClick(
        provider = provider,
        nativeSignInState = NativeSignInState(KotlinXSerializer()),
    )
}

private val LoginProvider.key: String
    get() = name.lowercase()

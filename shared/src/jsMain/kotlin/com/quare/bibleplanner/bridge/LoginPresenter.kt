@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.legal.LegalUrl
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.login.presentation.LoginViewModel
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the LoginProvider and LoginError enums, so the login sheet's state crosses as their keys:
 * providers lists "google" and "apple" in the order to show them, loadingProvider is the one whose sign-in is starting,
 * and error is "connection", "email_required" or "generic", null when the last try didn't fail.
 */
class JsLoginState internal constructor(
    val providers: Array<String>,
    val loadingProvider: String?,
    val error: String?,
)

/*
 * Why: the login sheet, a dialog route. React reaches its ViewModel through this presenter, which maps its state to
 * exported types and clears its ViewModelHolder on dispose(). On the web the ViewModel's sign-in starter redirects the
 * page to the provider's OAuth page (WebSignInStarter), so no native sign-in result ever comes back to this page: the
 * Google account dialog and the result snackbar the other UIs show never appear here. Before it leaves, the back stack
 * is saved for the page that comes back (SignInReturnStack). The legal links come from LegalUrl, so TypeScript never
 * copies them.
 */
class LoginPresenter {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(LoginViewModel::class) { koin.get() }
    private val backStack = koin.get<AppBackStack>()

    val termsOfServiceUrl: String = LegalUrl.TERMS_OF_SERVICE

    val privacyPolicyUrl: String = LegalUrl.PRIVACY_POLICY

    fun observeState(onChange: (JsLoginState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: a key that names no provider (a stale render) is ignored.
    fun handleProviderClick(provider: String) {
        val event = provider.toSocialLoginClickOrNull() ?: return
        SignInReturnStack.save(backStack.entries.value)
        send(event)
    }

    fun handleNotNow() {
        send(LoginUiEvent.NotNowClick)
    }

    fun handleDismiss() {
        send(LoginUiEvent.DismissClick)
    }

    // Why: the sheet closed in this page, so no sign-in left it: a later reload starts on the main screen.
    fun dispose() {
        SignInReturnStack.clear()
        holder.clear()
    }

    private fun send(event: LoginUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

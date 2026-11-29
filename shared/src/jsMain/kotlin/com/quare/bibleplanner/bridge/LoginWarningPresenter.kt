@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.loginwarning.presentation.model.LoginWarningUiEvent
import com.quare.bibleplanner.feature.loginwarning.presentation.viewmodel.LoginWarningViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the alert that asks to log in before something that needs an account, a dialog route. Its ViewModel has no
 * state: reason is the LoginWarningReason key ("purchase", "day_study", "preferences_theme"...), which picks the
 * message, and the ViewModel replaces the alert with the login sheet or pops it.
 */
class LoginWarningPresenter(
    route: JsLoginWarningRoute,
) {
    private val holder = ViewModelHolder(LoginWarningViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    val reason: String
        get() = holder.viewModel.reason.key

    fun handleLogin() {
        holder.viewModel.onEvent(LoginWarningUiEvent.OnLoginClick)
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(LoginWarningUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }
}

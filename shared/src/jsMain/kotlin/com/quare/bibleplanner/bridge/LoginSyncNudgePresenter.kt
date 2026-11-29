@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.loginsyncnudge.presentation.model.LoginSyncNudgeUiEvent
import com.quare.bibleplanner.feature.loginsyncnudge.presentation.viewmodel.LoginSyncNudgeViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the alert that offers to log in after a change saved only on this device, a dialog route. Its only state is
 * the don't show again checkbox; the ViewModel snoozes or turns off the nudge as it closes it.
 */
class LoginSyncNudgePresenter {
    private val holder = ViewModelHolder(LoginSyncNudgeViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeDontShowAgain(onChange: (Boolean) -> Unit): JsWatch {
        val watch = holder.viewModel.dontShowAgainWatcher.observe(onChange)
        return JsWatch(watch::cancel)
    }

    fun handleDontShowAgainToggle(isChecked: Boolean) {
        send(LoginSyncNudgeUiEvent.OnDontShowAgainToggled(isChecked))
    }

    fun handleLogin() {
        send(LoginSyncNudgeUiEvent.OnLoginClick)
    }

    fun handleNotNow() {
        send(LoginSyncNudgeUiEvent.OnNotNow)
    }

    fun handleDismiss() {
        send(LoginSyncNudgeUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: LoginSyncNudgeUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

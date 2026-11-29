@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiAction
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiEvent
import com.quare.bibleplanner.feature.accountdetails.presentation.viewmodel.AccountDetailsViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use a Loadable, an Instant or the sealed RelativeTime, so the account crosses as plain values.
 * isAccountInfoLoading tells the loading account apart from a signed out one (accountInfo null for both), and devices
 * is null while they load.
 */
class JsAccountDetailsState internal constructor(
    val isAccountInfoLoading: Boolean,
    val accountInfo: JsAccountInfo?,
    val devices: Array<JsDevice>?,
    val isDevicesExpanded: Boolean,
)

/*
 * Why: loginMethod is "google", "apple" or "other". The last login is a day as the other UIs word it with the local
 * date and time it happened ("2026-01-31T14:05"), and createdDate the local ISO date ("2026-01-31"); each is null when
 * the account doesn't say.
 */
class JsAccountInfo internal constructor(
    val loginMethod: String,
    val lastSignInDay: JsRelativeDate?,
    val lastSignInDateTime: String?,
    val createdDate: String?,
)

// Why: formFactor is "phone", "tablet", "computer" or "unknown".
class JsDevice internal constructor(
    val id: String,
    val name: String,
    val formFactor: String,
    val isCurrentDevice: Boolean,
    val locationLine: String?,
    val lastActive: JsRelativeTime,
    val isSigningOut: Boolean,
)

/*
 * Why: the shared RelativeTime, for a device's last activity and a chat conversation's. kind is "just_now",
 * "minutes_ago", "hours_ago" (count says how many) or "older", whose day is in date as the release notes' dates are.
 */
class JsRelativeTime internal constructor(
    val kind: String,
    val count: Int?,
    val date: JsRelativeDate?,
)

/*
 * Why: the account details sheet, a dialog route. React reaches its ViewModel through this presenter, which maps its
 * state to exported types and clears its ViewModelHolder on dispose(). The shared sheet closes itself rather than
 * through its ViewModel, so handleDismiss() pops the route as the Compose and SwiftUI sheets do.
 */
class AccountDetailsPresenter {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(AccountDetailsViewModel::class) { koin.get() }
    private val navigator = koin.get<Navigator>()

    fun observeState(onChange: (JsAccountDetailsState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: key is "device_signed_out" or "action_error", which the web translates.
    fun observeMessage(onMessage: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is AccountDetailsUiAction.ShowSnackbar -> onMessage(action.message.name.lowercase())
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleToggleDevices() {
        send(AccountDetailsUiEvent.OnToggleDevices)
    }

    // Why: a device id the state no longer lists (signed out meanwhile) is ignored.
    fun handleRenameDeviceClick(deviceId: String) {
        val device = holder.viewModel.uiState.value
            .findDevice(deviceId) ?: return
        send(AccountDetailsUiEvent.OnRenameDeviceClick(device))
    }

    fun handleSignOutDeviceClick(deviceId: String) {
        val device = holder.viewModel.uiState.value
            .findDevice(deviceId) ?: return
        send(AccountDetailsUiEvent.OnSignOutDeviceClick(device))
    }

    fun handleLogoutClick() {
        send(AccountDetailsUiEvent.OnLogoutClick)
    }

    fun handleDismiss() {
        navigator.navigateBack()
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: AccountDetailsUiEvent) {
        holder.viewModel.onEvent(event)
    }
}

package com.quare.bibleplanner.feature.accountdetails.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.devices.domain.model.DeviceModel
import com.quare.bibleplanner.core.devices.domain.usecase.ObserveDevices
import com.quare.bibleplanner.core.devices.domain.usecase.SignOutDevice
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.model.UserModel
import com.quare.bibleplanner.core.user.domain.usecase.ObserveCurrentUser
import com.quare.bibleplanner.feature.accountdetails.presentation.mapper.DeviceUiModelMapper
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsMessage
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiAction
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiEvent
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiState
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountInfo
import com.quare.bibleplanner.feature.accountdetails.presentation.model.DeviceUiModel
import com.quare.bibleplanner.feature.accountdetails.presentation.model.LoginMethod
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.quare.loadable.Loadable
import software.quare.loadable.map
import software.quare.loadable.toLoaded

class AccountDetailsViewModel internal constructor(
    private val signOutDevice: SignOutDevice,
    private val navigator: Navigator,
    observeCurrentUser: ObserveCurrentUser,
    observeDevices: ObserveDevices,
    deviceUiModelMapper: DeviceUiModelMapper,
    trackEvent: TrackEvent,
) : TrackedViewModel<AccountDetailsUiEvent>(trackEvent) {
    val uiAction: SharedFlow<AccountDetailsUiAction>
        field = MutableSharedFlow<AccountDetailsUiAction>()

    private val isDevicesExpanded = MutableStateFlow(false)
    private val signingOutDeviceIds = MutableStateFlow<Set<String>>(emptySet())

    private val accountInfoFlow: Flow<Loadable<AccountInfo?>> = observeCurrentUser()
        .map<UserModel?, Loadable<AccountInfo?>> { user -> Loadable.Loaded(user?.toAccountInfo()) }
        .onStart { emit(Loadable.Loading) }

    private val devicesFlow: Flow<Loadable<List<DeviceUiModel>>> = observeDevices()
        .map<List<DeviceModel>, Loadable<List<DeviceUiModel>>> { devices ->
            devices.map(deviceUiModelMapper::map).toLoaded()
        }.onStart { emit(Loadable.Loading) }

    val uiState: StateFlow<AccountDetailsUiState> = combine(
        accountInfoFlow,
        devicesFlow,
        isDevicesExpanded,
        signingOutDeviceIds,
    ) { accountInfo, devices, expanded, signingOutIds ->
        AccountDetailsUiState(
            accountInfo = accountInfo,
            devices = devices.withSigningOut(signingOutIds),
            isDevicesExpanded = expanded,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = createInitialState(),
    )

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<AccountDetailsUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<AccountDetailsUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    /*
     * Why: a sheet can report one close twice (its close button and its dismiss request), or a close right after it
     * gave way to the logout dialog; it leaves once, so the dismissal is tracked once and a late close can't pop the
     * dialog that replaced it. The pop goes through navigateBackFrom, so a close while another route is on top (the
     * rename dialog) never pops that route.
     */
    private var hasLeft = false

    override fun handleEvent(event: AccountDetailsUiEvent) {
        when (event) {
            AccountDetailsUiEvent.OnToggleDevices -> toggleDevices()

            is AccountDetailsUiEvent.OnRenameDeviceClick -> navigator.navigate(
                RenameDeviceNavRoute(
                    deviceRowId = event.device.id,
                    currentName = event.device.name,
                ),
            )

            is AccountDetailsUiEvent.OnSignOutDeviceClick -> signOutDeviceClick(event.device)

            AccountDetailsUiEvent.OnLogoutClick -> leaveForLogout()

            AccountDetailsUiEvent.OnClose -> close()
        }
    }

    private fun close() {
        leave {
            trackEvent(AnalyticsEventNames.ACCOUNT_DETAILS_DISMISSED, emptyMap())
            navigator.navigateBackFrom(AccountDetailsNavRoute)
        }
    }

    private fun leaveForLogout() {
        leave { navigator.navigateReplacingTop(LogoutNavRoute) }
    }

    private fun leave(navigate: () -> Unit) {
        if (hasLeft) return
        hasLeft = true
        navigate()
    }

    private fun toggleDevices() {
        val isExpanded = !isDevicesExpanded.value
        isDevicesExpanded.value = isExpanded
        trackEvent(
            AnalyticsEventNames.CONNECTED_DEVICES_TOGGLED,
            mapOf(AnalyticsParams.IS_EXPANDED to isExpanded),
        )
    }

    private fun signOutDeviceClick(device: DeviceUiModel) {
        if (device.isCurrentDevice) {
            leaveForLogout()
            return
        }
        if (device.id in signingOutDeviceIds.value) return
        trackEvent(AnalyticsEventNames.DEVICE_SIGNED_OUT, emptyMap())
        signingOutDeviceIds.update { ids -> ids + device.id }
        viewModelScope.launch {
            signOutDevice(device.id).fold(
                onSuccess = {
                    emitAction(AccountDetailsUiAction.ShowSnackbar(AccountDetailsMessage.DEVICE_SIGNED_OUT))
                },
                onFailure = {
                    signingOutDeviceIds.update { ids -> ids - device.id }
                    emitAction(AccountDetailsUiAction.ShowSnackbar(AccountDetailsMessage.ACTION_ERROR))
                },
            )
        }
    }

    private fun Loadable<List<DeviceUiModel>>.withSigningOut(
        signingOutIds: Set<String>,
    ): Loadable<List<DeviceUiModel>> = this.map { devices ->
        devices.map { it.copy(isSigningOut = it.id in signingOutIds) }
    }

    private fun emitAction(action: AccountDetailsUiAction) {
        viewModelScope.launch { uiAction.emit(action) }
    }

    private fun createInitialState(): AccountDetailsUiState = AccountDetailsUiState(
        accountInfo = Loadable.Loading,
        devices = Loadable.Loading,
        isDevicesExpanded = false,
    )

    private fun UserModel.toAccountInfo(): AccountInfo = AccountInfo(
        loginMethod = provider.toLoginMethod(),
        lastSignInAt = lastSignInAt,
        createdAt = createdAt,
    )

    private fun String?.toLoginMethod(): LoginMethod = when (this?.lowercase()) {
        PROVIDER_GOOGLE -> LoginMethod.GOOGLE
        PROVIDER_APPLE -> LoginMethod.APPLE
        else -> LoginMethod.OTHER
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val PROVIDER_GOOGLE = "google"
        const val PROVIDER_APPLE = "apple"
    }
}

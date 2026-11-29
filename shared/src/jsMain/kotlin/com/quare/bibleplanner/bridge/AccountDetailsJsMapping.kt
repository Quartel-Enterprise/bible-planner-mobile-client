package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.date.RelativeTime
import com.quare.bibleplanner.core.date.toDateRepresentation
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiState
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountInfo
import com.quare.bibleplanner.feature.accountdetails.presentation.model.DeviceUiModel
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import software.quare.loadable.loadedOrNull
import software.quare.loadable.valueOrNull
import kotlin.time.Instant

/*
 * Why: the mapping of AccountDetailsPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun AccountDetailsUiState.toJs(): JsAccountDetailsState {
    val loadedAccountInfo = accountInfo.loadedOrNull()
    return JsAccountDetailsState(
        isAccountInfoLoading = loadedAccountInfo == null,
        accountInfo = loadedAccountInfo?.value?.toJs(),
        devices = devices.valueOrNull()?.map { device -> device.toJs() }?.toTypedArray(),
        isDevicesExpanded = isDevicesExpanded,
    )
}

internal fun AccountDetailsUiState.findDevice(deviceId: String): DeviceUiModel? =
    devices.valueOrNull()?.firstOrNull { device -> device.id == deviceId }

// Why: the dates are read in the device's time zone, as the other UIs show them.
private fun AccountInfo.toJs(): JsAccountInfo {
    val lastSignIn = lastSignInAt?.toDeviceDateTime()
    return JsAccountInfo(
        loginMethod = loginMethod.name.lowercase(),
        lastSignInDay = lastSignIn?.date?.toDateRepresentation()?.toJs(),
        lastSignInDateTime = lastSignIn?.toString(),
        createdDate = createdAt?.toDeviceDateTime()?.date?.toString(),
    )
}

private fun Instant.toDeviceDateTime(): LocalDateTime = toLocalDateTime(TimeZone.currentSystemDefault())

private fun DeviceUiModel.toJs(): JsDevice = JsDevice(
    id = id,
    name = name,
    formFactor = formFactor.name.lowercase(),
    isCurrentDevice = isCurrentDevice,
    locationLine = locationLine,
    lastActive = lastActive.toJs(),
    isSigningOut = isSigningOut,
)

// Why: internal, since the chat history dates its conversations the same way.
internal fun RelativeTime.toJs(): JsRelativeTime = when (this) {
    RelativeTime.JustNow -> JsRelativeTime(
        kind = "just_now",
        count = null,
        date = null,
    )

    is RelativeTime.MinutesAgo -> JsRelativeTime(
        kind = "minutes_ago",
        count = minutes,
        date = null,
    )

    is RelativeTime.HoursAgo -> JsRelativeTime(
        kind = "hours_ago",
        count = hours,
        date = null,
    )

    is RelativeTime.OlderThanADay -> JsRelativeTime(
        kind = "older",
        count = null,
        date = representation.toJs(),
    )
}

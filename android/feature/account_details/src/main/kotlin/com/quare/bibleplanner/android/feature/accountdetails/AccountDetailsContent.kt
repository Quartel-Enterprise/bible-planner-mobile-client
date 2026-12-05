package com.quare.bibleplanner.android.feature.accountdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.sheet.SheetExitAnimationEffect
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiEvent
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiState
import com.quare.bibleplanner.feature.accountdetails.presentation.model.DeviceUiModel
import software.quare.loadable.valueOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountDetailsContent(
    uiState: AccountDetailsUiState,
    onEvent: (AccountDetailsUiEvent) -> Unit,
    onClose: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetCloseGuard = rememberSheetCloseGuard()
    val renameGuard = rememberSheetCloseGuard()
    SheetExitAnimationEffect(
        animateOut = sheetState::hide,
        animateBackIn = sheetState::show,
    )
    ModalBottomSheet(
        onDismissRequest = { sheetCloseGuard.close(onClose) },
        sheetState = sheetState,
        sheetGesturesEnabled = !sheetCloseGuard.isClosing,
    ) {
        Column(
            modifier = Modifier
                .blockPointerInput(isBlocked = sheetCloseGuard.isClosing)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.account_details_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            AccountInfoSection(accountInfo = uiState.accountInfo)
            ConnectedDevicesSection(
                devices = uiState.devices,
                isExpanded = uiState.isDevicesExpanded,
                onToggleClick = { onEvent(AccountDetailsUiEvent.OnToggleDevices) },
                /*
                 * Why: the rename dialog opens over this sheet without popping it. Its own guard keeps a double tap
                 * from opening the dialog twice without blocking a real dismiss of the sheet afterwards.
                 */
                onRenameClick = { device ->
                    renameGuard.close { onEvent(AccountDetailsUiEvent.OnRenameDeviceClick(device)) }
                },
                onSignOutClick = { device -> handleSignOutClick(device, sheetCloseGuard::close, onEvent) },
            )
            if (uiState.accountInfo.valueOrNull() != null) {
                LogoutRow(onClick = { sheetCloseGuard.close { onEvent(AccountDetailsUiEvent.OnLogoutClick) } })
            }
        }
    }
}

private fun handleSignOutClick(
    device: DeviceUiModel,
    close: (() -> Unit) -> Unit,
    onEvent: (AccountDetailsUiEvent) -> Unit,
) {
    val event = AccountDetailsUiEvent.OnSignOutDeviceClick(device)
    // Why: signing out this device replaces the sheet with the logout dialog, while another device stays in the list.
    if (device.isCurrentDevice) {
        close { onEvent(event) }
    } else {
        onEvent(event)
    }
}

// Why: signing out is confirmed in the dialog this row opens, where the red is, so the row itself stays neutral.
@Composable
private fun LogoutRow(onClick: () -> Unit) {
    SegmentedListColumn {
        SegmentedListRow(
            onClick = onClick,
            color = accountRowColor(),
        ) {
            AccountIconTile(icon = Icons.AutoMirrored.Rounded.Logout)
            Text(
                text = stringResource(R.string.account_details_logout),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Why: the sheet is already one step above the page, so its rows take the next one to still read as surfaces.
@Composable
internal fun accountRowColor(): Color = MaterialTheme.colorScheme.surfaceContainer

@Composable
internal fun AccountIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

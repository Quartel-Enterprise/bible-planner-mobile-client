package com.quare.bibleplanner.android.designsystem.sync

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.android.designsystem.sheet.SheetSwitchRow

// Why: logged out, the row is blocked instead of disabled, so the tap can explain that syncing needs an account.
@Composable
fun SyncAcrossDevicesRow(
    description: String,
    isChecked: Boolean,
    isLoggedIn: Boolean,
    onToggle: (Boolean) -> Unit,
    onBlockedClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetSwitchRow(
        title = stringResource(R.string.sync_across_devices_title),
        subtitle = description,
        isChecked = isChecked,
        onToggle = onToggle,
        modifier = modifier,
        onBlockedClick = onBlockedClick.takeUnless { isLoggedIn },
    )
}

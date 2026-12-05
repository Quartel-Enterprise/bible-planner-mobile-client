package com.quare.bibleplanner.android.feature.accountdetails

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.feature.accountdetails.presentation.model.DeviceUiModel
import software.quare.loadable.Loadable

private const val SKELETON_ROWS = 2

@Composable
internal fun ConnectedDevicesSection(
    devices: Loadable<List<DeviceUiModel>>,
    isExpanded: Boolean,
    onToggleClick: () -> Unit,
    onRenameClick: (DeviceUiModel) -> Unit,
    onSignOutClick: (DeviceUiModel) -> Unit,
) {
    SegmentedListColumn {
        DevicesHeader(
            devices = devices,
            isExpanded = isExpanded,
            onClick = onToggleClick,
        )
        AnimatedVisibility(visible = isExpanded) {
            when (devices) {
                Loadable.Loading -> DevicesSkeleton()

                is Loadable.Loaded -> Column(verticalArrangement = Arrangement.spacedBy(segmentedListGap)) {
                    devices.value.forEach { device ->
                        // Why: an open row menu must stay with its device when a signed out one leaves the list.
                        key(device.id) {
                            DeviceRow(
                                device = device,
                                onRenameClick = { onRenameClick(device) },
                                onSignOutClick = { onSignOutClick(device) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevicesHeader(
    devices: Loadable<List<DeviceUiModel>>,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    SegmentedListRow(
        onClick = onClick,
        color = accountRowColor(),
    ) {
        Text(
            text = stringResource(R.string.account_details_connected_devices),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
        DevicesCountLabel(devices = devices)
        Icon(
            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DevicesCountLabel(devices: Loadable<List<DeviceUiModel>>) {
    when (devices) {
        Loadable.Loading -> PlaceholderBox(
            modifier = Modifier
                .width(56.dp)
                .height(12.dp),
        )

        is Loadable.Loaded -> Text(
            text = pluralStringResource(
                R.plurals.account_details_devices_active,
                devices.value.size,
                devices.value.size,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DevicesSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(segmentedListGap)) {
        repeat(SKELETON_ROWS) {
            SegmentedListRow(
                color = accountRowColor(),
                minHeight = 64.dp,
            ) {
                PlaceholderBox(modifier = Modifier.size(40.dp))
                Column(modifier = Modifier.weight(1f)) {
                    PlaceholderBox(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(14.dp),
                    )
                    PlaceholderBox(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .fillMaxWidth(0.7f)
                            .height(12.dp),
                    )
                }
            }
        }
    }
}

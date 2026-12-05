package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.rememberDateTimeLabel
import com.quare.bibleplanner.android.designsystem.dialog.AppAlertDialog
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState

@Composable
internal fun SubscriptionDetailsContent(
    state: SubscriptionDetailsUiState.Loaded,
    onManageClick: () -> Unit,
    onClose: () -> Unit,
) {
    AppAlertDialog(
        title = stringResource(R.string.subscription_details_status_title),
        confirmText = stringResource(R.string.subscription_details_close),
        onConfirm = onClose,
        dismissText = null,
        onDismiss = onClose,
        icon = Icons.Outlined.WorkspacePremium,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DetailRow(
                label = null,
                value = stringResource(R.string.subscription_details_active),
                supporting = stringResource(state.planType.toLabel()),
                shape = createSegmentedListItemShape(
                    index = 0,
                    count = 1,
                ),
            )
            val purchaseRows = buildPurchaseRows(state)
            if (purchaseRows.isNotEmpty()) {
                SegmentedListTitle(
                    text = stringResource(R.string.subscription_details_purchase_title),
                    modifier = Modifier.padding(top = 8.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(segmentedListGap)) {
                    purchaseRows.forEachIndexed { index, row ->
                        DetailRow(
                            label = row.label,
                            value = row.value,
                            supporting = null,
                            shape = createSegmentedListItemShape(
                                index = index,
                                count = purchaseRows.size,
                            ),
                        )
                    }
                }
            }
            ManageSection(
                store = state.store,
                onManageClick = onManageClick,
            )
        }
    }
}

/*
 * Why: a subscription can only be changed or cancelled where it was bought. One from Google Play opens Play's
 * own page; one from another store names that store, since nothing on this device can change it.
 */
@Composable
private fun ManageSection(
    store: PurchaseStore?,
    onManageClick: () -> Unit,
) {
    when (store) {
        PurchaseStore.PLAY_STORE -> SegmentedListColumn(modifier = Modifier.padding(top = 8.dp)) {
            SegmentedListRow(onClick = onManageClick) {
                Text(
                    text = stringResource(R.string.subscription_details_manage),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        PurchaseStore.APP_STORE -> ManageElsewhereText(textRes = R.string.subscription_details_manage_app_store)

        PurchaseStore.WEB -> ManageElsewhereText(textRes = R.string.subscription_details_manage_web)

        null -> Unit
    }
}

@Composable
private fun ManageElsewhereText(
    @StringRes textRes: Int,
) {
    Text(
        text = stringResource(textRes),
        modifier = Modifier.padding(horizontal = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private class PurchaseRow(
    val label: String,
    val value: String,
)

// Why: each line only shows when the store sent its data, and the group's corners depend on how many are left.
@Composable
private fun buildPurchaseRows(state: SubscriptionDetailsUiState.Loaded): List<PurchaseRow> = buildList {
    state.purchaseDate?.let { date ->
        add(
            PurchaseRow(
                label = stringResource(R.string.subscription_details_purchase_date),
                value = rememberDateTimeLabel(date),
            ),
        )
    }
    state.expirationDate?.let { date ->
        add(
            PurchaseRow(
                label = stringResource(
                    if (state.willRenew) {
                        R.string.subscription_details_renews
                    } else {
                        R.string.subscription_details_expires
                    },
                ),
                value = rememberDateTimeLabel(date),
            ),
        )
    }
    state.store?.let { store ->
        add(
            PurchaseRow(
                label = stringResource(R.string.subscription_details_origin),
                value = stringResource(store.toLabel()),
            ),
        )
    }
}

@Composable
private fun DetailRow(
    label: String?,
    value: String,
    supporting: String?,
    shape: Shape,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(
                    horizontal = 16.dp,
                    vertical = 8.dp,
                ),
            verticalArrangement = Arrangement.Center,
        ) {
            label?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (label == null) FontWeight.SemiBold else FontWeight.Normal,
            )
            supporting?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@StringRes
private fun ProPlanType.toLabel(): Int = when (this) {
    ProPlanType.MONTHLY -> R.string.subscription_details_plan_pro_monthly
    ProPlanType.ANNUAL -> R.string.subscription_details_plan_pro_annual
    ProPlanType.UNKNOWN -> R.string.subscription_details_plan_pro
}

@StringRes
private fun PurchaseStore.toLabel(): Int = when (this) {
    PurchaseStore.PLAY_STORE -> R.string.subscription_details_store_google_play
    PurchaseStore.APP_STORE -> R.string.subscription_details_store_app_store
    PurchaseStore.WEB -> R.string.subscription_details_store_web
}

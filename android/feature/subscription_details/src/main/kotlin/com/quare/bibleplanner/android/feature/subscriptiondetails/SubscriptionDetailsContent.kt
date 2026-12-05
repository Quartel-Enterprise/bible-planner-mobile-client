package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WorkspacePremium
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
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState

@Composable
internal fun SubscriptionDetailsContent(
    state: SubscriptionDetailsUiState.Loaded,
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
        }
    }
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

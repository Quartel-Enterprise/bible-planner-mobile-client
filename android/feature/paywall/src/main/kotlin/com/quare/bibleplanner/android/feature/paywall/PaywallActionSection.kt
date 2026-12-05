package com.quare.bibleplanner.android.feature.paywall

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.sheet.SheetActionButtonText
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState

private const val PRICE_ALPHA = 0.75f
private const val RESTORE_LINK_TAG = "restore"

@Composable
internal fun PaywallActionSection(
    uiState: PaywallUiState,
    buttonHeight: Dp,
    onStartProClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onLegalLinkClick: (PaywallLegalLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        is PaywallUiState.Success -> Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StartProButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = buttonHeight),
                isLoading = uiState.isPurchasing,
                priceDescription = selectedPlanPriceText(uiState),
                onClick = onStartProClick,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PaywallLegalFooter(
                uiState = uiState,
                onRestoreClick = onRestoreClick,
                onLegalLinkClick = onLegalLinkClick,
            )
        }

        // Why: the plans show a skeleton in the page, so the bar only holds the button's place until they arrive.
        PaywallUiState.Loading -> PaywallLoadingIndicator(modifier = modifier.heightIn(min = buttonHeight))

        PaywallUiState.Error -> Unit
    }
}

@Composable
internal fun StartProButton(
    isLoading: Boolean,
    priceDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        modifier = modifier,
        onClick = onClick,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
        } else {
            SheetActionButtonText(text = stringResource(R.string.paywall_subscribe))
            if (priceDescription != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    modifier = Modifier.weight(
                        weight = 1f,
                        fill = false,
                    ),
                    text = "· $priceDescription",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = LocalContentColor.current.copy(alpha = PRICE_ALPHA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun PaywallLegalFooter(
    uiState: PaywallUiState.Success,
    onRestoreClick: () -> Unit,
    onLegalLinkClick: (PaywallLegalLink) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RestorePurchaseText(onClick = onRestoreClick)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(14.dp),
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = paywallTermsText(uiState),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PaywallLegalLinkRow(onLegalLinkClick = onLegalLinkClick)
    }
}

// Why: the stores ask a subscription screen to carry both documents, and 48dp targets keep the small links tappable.
@Composable
private fun PaywallLegalLinkRow(onLegalLinkClick: (PaywallLegalLink) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        PaywallLegalLinkButton(
            text = stringResource(R.string.paywall_terms_of_service),
            onClick = { onLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE) },
        )
        Text(
            text = "·",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PaywallLegalLinkButton(
            text = stringResource(R.string.paywall_privacy_policy),
            onClick = { onLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY) },
        )
    }
}

@Composable
private fun PaywallLegalLinkButton(
    text: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            textDecoration = TextDecoration.Underline,
        )
    }
}

/*
 * Why: the stores ask a subscription screen to say, next to the button, what renews, for how much and how often.
 * One string holds the whole sentence, so each language orders it its own way.
 */
@Composable
private fun paywallTermsText(uiState: PaywallUiState.Success): String {
    val selectedPlan = uiState.subscriptionPlans.firstOrNull { plan -> plan.isSelected }
    return if (selectedPlan == null) {
        stringResource(R.string.paywall_footer_payment_info, uiState.storeName)
    } else {
        stringResource(
            R.string.paywall_footer_terms,
            selectedPlan.priceDescription,
            stringResource(selectedPlan.type.toPeriod()),
            uiState.storeName,
        )
    }
}

// Why: with no plans there is nothing to buy; the outline keeps the error from reading as a filled action.
@Composable
internal fun PaywallErrorCard(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.error,
                shape = RoundedCornerShape(20.dp),
            ).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
            Text(
                text = stringResource(R.string.paywall_error_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        OutlinedButton(
            onClick = onRetryClick,
            modifier = Modifier.heightIn(min = 56.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
        ) {
            Icon(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                text = stringResource(R.string.paywall_retry),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PaywallLoadingIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator()
    }
}

@Composable
internal fun selectedPlanPriceText(uiState: PaywallUiState.Success): String? {
    val selectedPlan = uiState.subscriptionPlans.firstOrNull { plan -> plan.isSelected } ?: return null
    return "${selectedPlan.priceDescription}/${stringResource(selectedPlan.type.toPeriodUnit())}"
}

@Composable
private fun RestorePurchaseText(onClick: () -> Unit) {
    val question = stringResource(R.string.paywall_already_subscribed)
    val action = stringResource(R.string.paywall_restore_purchase)
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        ),
    )
    Text(
        modifier = Modifier.fillMaxWidth(),
        text = buildAnnotatedString {
            withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                append("$question ")
            }
            withLink(
                LinkAnnotation.Clickable(
                    tag = RESTORE_LINK_TAG,
                    styles = linkStyles,
                    linkInteractionListener = { onClick() },
                ),
            ) {
                append(action)
            }
        },
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

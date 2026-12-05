package com.quare.bibleplanner.android.feature.paywall

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.model.SubscriptionPlanPresentationModel

private const val ANIMATION_TIME_MILLIS = 350
private val planShape = RoundedCornerShape(20.dp)

@Composable
internal fun SubscriptionPlanList(
    subscriptionPlans: List<SubscriptionPlanPresentationModel>,
    onPlanSelected: (SubscriptionPlanType) -> Unit,
    itemSpacing: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        subscriptionPlans.forEach { plan ->
            Box {
                SubscriptionPlanCard(
                    modifier = Modifier.fillMaxWidth(),
                    isSelected = plan.isSelected,
                    onClick = { onPlanSelected(plan.type) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = plan.isSelected,
                            onClick = null,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            PlanTitleRow(plan = plan)
                            Spacer(modifier = Modifier.height(2.dp))
                            PlanDescriptionText(type = plan.type)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = plan.priceDescription,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = stringResource(plan.type.toPeriod()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SubscriptionPlanRow(
    subscriptionPlans: List<SubscriptionPlanPresentationModel>,
    onPlanSelected: (SubscriptionPlanType) -> Unit,
    itemSpacing: Dp,
    priceFontSize: TextUnit,
    priceUnitFontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        subscriptionPlans.forEach { plan ->
            SubscriptionPlanCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                isSelected = plan.isSelected,
                onClick = { onPlanSelected(plan.type) },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 14.dp,
                            vertical = 12.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = plan.isSelected,
                            onClick = null,
                        )
                        PlanTitleRow(plan = plan)
                    }
                    PlanDescriptionText(type = plan.type)
                    PlanPriceText(
                        price = plan.priceDescription,
                        periodUnit = stringResource(plan.type.toPeriodUnit()),
                        priceFontSize = priceFontSize,
                        priceUnitFontSize = priceUnitFontSize,
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionPlanCard(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Why: both plans share one neutral surface, and only the outline says which one is chosen.
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = ANIMATION_TIME_MILLIS),
        label = "planBorderColor",
    )
    Card(
        modifier = modifier
            .clip(planShape)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = planShape,
        border = BorderStroke(
            width = 2.dp,
            color = borderColor,
        ),
        content = content,
    )
}

@Composable
private fun PlanTitleRow(plan: SubscriptionPlanPresentationModel) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(plan.type.toTitle()),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        plan.savePercentage?.let { savePercentage -> PlanDiscountBadge(savePercentage = savePercentage) }
    }
}

@Composable
private fun PlanDescriptionText(type: SubscriptionPlanType) {
    Text(
        text = stringResource(type.toDescription()),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PlanPriceText(
    price: String,
    periodUnit: String,
    priceFontSize: TextUnit,
    priceUnitFontSize: TextUnit,
) {
    Text(
        text = buildAnnotatedString {
            withStyle(
                style = SpanStyle(
                    fontSize = priceFontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.3).sp,
                ),
            ) {
                append(price)
            }
            withStyle(
                style = SpanStyle(
                    fontSize = priceUnitFontSize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                append(" /$periodUnit")
            }
        },
        maxLines = 1,
        softWrap = false,
    )
}

// Why: the saving is a soft highlight, so it is tonal: no orange or gold, and tertiary is still undecided.
@Composable
private fun PlanDiscountBadge(
    savePercentage: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(R.string.paywall_save_percent, savePercentage),
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = CircleShape,
            ).padding(
                horizontal = 8.dp,
                vertical = 2.dp,
            ),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        fontWeight = FontWeight.Bold,
    )
}

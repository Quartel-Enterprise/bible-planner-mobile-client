package com.quare.bibleplanner.android.feature.paywall

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.paywall.presentation.model.PremiumFeature

private val backButtonBottomSpacing = 12.dp

@Composable
internal fun PaywallLandscapeValuePanel(
    premiumFeatures: List<PremiumFeature>,
    dimensions: PaywallLandscapeDimensions,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Why: a whole pane in the brand blue would compete with the Subscribe button, so the benefits sit on a neutral one.
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .verticalScroll(rememberScrollState())
            .padding(
                start = dimensions.panelPaddingStart,
                top = dimensions.panelPaddingTop,
                end = dimensions.panelPaddingEnd,
                bottom = dimensions.panelPaddingBottom,
            ),
    ) {
        if (dimensions.isHeroBesideBack) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PaywallBackButton(onClick = onBackClick)
                PaywallHeroRow(titleFontSize = dimensions.heroTitleFontSize)
            }
        } else {
            PaywallBackButton(onClick = onBackClick)
            Spacer(modifier = Modifier.height(backButtonBottomSpacing))
            PaywallHeroRow(
                titleFontSize = dimensions.heroTitleFontSize,
                modifier = Modifier.padding(start = dimensions.panelContentStartPadding),
            )
        }
        // Why: the benefits come with the plans, so the heading doesn't stand over nothing while they load or fail.
        if (premiumFeatures.isNotEmpty()) {
            Spacer(modifier = Modifier.height(dimensions.heroBottomSpacing))
            PaywallUnlockTitle(modifier = Modifier.padding(start = dimensions.panelContentStartPadding))
            Spacer(modifier = Modifier.height(12.dp))
            PremiumFeatureList(
                modifier = Modifier.padding(start = dimensions.panelContentStartPadding),
                premiumFeatures = premiumFeatures,
                itemSpacing = dimensions.featureSpacing,
                iconSize = dimensions.featureIconSize,
            )
        }
    }
}

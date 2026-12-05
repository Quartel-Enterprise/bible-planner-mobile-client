package com.quare.bibleplanner.android.feature.paywall

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.dialog.rememberAlertDialogResolution
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.layout.ReserveBottomOverlayHeightEffect
import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiEvent
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState

private val landscapeMinWidth = 600.dp
private val compactLandscapeMaxHeight = 480.dp
private val valuePanelMaxWidth = 400.dp
private val portraitContentMaxWidth = 640.dp
private val portraitFeatureSpacing = 12.dp
private val portraitFeatureIconSize = 22.dp
private val portraitPlansSpacing = 8.dp
private val portraitActionButtonHeight = 56.dp
private val portraitHeroTitleFontSize = 28.sp
private val actionBarShape = RoundedCornerShape(
    topStart = 28.dp,
    topEnd = 28.dp,
)
private const val VALUE_PANEL_WIDTH_FRACTION = 0.44f

@Composable
internal fun PaywallContent(
    uiState: PaywallUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (PaywallUiEvent) -> Unit,
) {
    // Why: the ViewModel pops the screen asynchronously, so a double tap on Back would also pop the screen below.
    val backGuard = rememberAlertDialogResolution()
    val actions = PaywallActions(
        onBackClick = { backGuard.resolve { onEvent(PaywallUiEvent.OnBackClick) } },
        onPlanSelected = { planType -> onEvent(PaywallUiEvent.OnPlanSelected(planType)) },
        onStartProClick = { onEvent(PaywallUiEvent.OnStartProJourneyClick) },
        onRestoreClick = { onEvent(PaywallUiEvent.OnRestorePurchases) },
        onRetryClick = { onEvent(PaywallUiEvent.OnRetryClick) },
        onLegalLinkClick = { link -> onEvent(PaywallUiEvent.OnLegalLinkClick(link)) },
    )
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Why: a fold only shapes the layout where the two panes show, so a flip phone keeps the phone layout.
        val isTwoPanes = maxWidth > landscapeMinWidth
        val density = LocalDensity.current
        val tabletopFold = LocalWindowFold.current?.takeIf { fold -> isTwoPanes && fold.isTabletop }
        val foldSplit = rememberFoldPaneSplit(windowWidthPx = constraints.maxWidth).takeIf { isTwoPanes }
        if (tabletopFold != null) {
            PaywallTabletopContent(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                actions = actions,
                foldTop = with(density) { tabletopFold.bounds.top.toDp() },
                foldHeight = with(density) { tabletopFold.bounds.height.toDp() },
            )
        } else if (isTwoPanes) {
            PaywallLandscapeContent(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                actions = actions,
                dimensions = if (maxHeight < compactLandscapeMaxHeight) {
                    PaywallLandscapeDimensions.Compact
                } else {
                    PaywallLandscapeDimensions.Regular
                },
                foldSplit = foldSplit,
            )
        } else {
            PaywallPortraitContent(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                actions = actions,
            )
        }
    }
}

private class PaywallActions(
    val onBackClick: () -> Unit,
    val onPlanSelected: (SubscriptionPlanType) -> Unit,
    val onStartProClick: () -> Unit,
    val onRestoreClick: () -> Unit,
    val onRetryClick: () -> Unit,
    val onLegalLinkClick: (PaywallLegalLink) -> Unit,
)

@Composable
private fun PaywallPortraitContent(
    uiState: PaywallUiState,
    snackbarHostState: SnackbarHostState,
    actions: PaywallActions,
) {
    var actionBarHeightPx by remember { mutableFloatStateOf(0f) }
    // Why: the error state has no bar, so nothing is reserved for the height the loading bar measured before it.
    val isActionBarShown = uiState != PaywallUiState.Error
    ReserveBottomOverlayHeightEffect { if (isActionBarShown) actionBarHeightPx else 0f }
    Scaffold(
        topBar = { PaywallTopBar(onBackClick = actions.onBackClick) },
        bottomBar = {
            if (isActionBarShown) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = portraitContentMaxWidth)
                            .fillMaxWidth()
                            .onSizeChanged { size -> actionBarHeightPx = size.height.toFloat() },
                        shape = actionBarShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        PaywallActionSection(
                            uiState = uiState,
                            buttonHeight = portraitActionButtonHeight,
                            onStartProClick = actions.onStartProClick,
                            onRestoreClick = actions.onRestoreClick,
                            onLegalLinkClick = actions.onLegalLinkClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(
                                    start = 16.dp,
                                    top = 16.dp,
                                    end = 16.dp,
                                    bottom = 24.dp,
                                ),
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = portraitContentMaxWidth)
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PaywallHeroRow(titleFontSize = portraitHeroTitleFontSize)
                when (uiState) {
                    is PaywallUiState.Success -> SubscriptionPlanList(
                        subscriptionPlans = uiState.subscriptionPlans,
                        onPlanSelected = actions.onPlanSelected,
                        itemSpacing = portraitPlansSpacing,
                    )

                    PaywallUiState.Loading -> PaywallPlansSkeleton(
                        isSideBySide = false,
                        itemSpacing = portraitPlansSpacing,
                    )

                    PaywallUiState.Error -> PaywallErrorCard(onRetryClick = actions.onRetryClick)
                }
                if (uiState is PaywallUiState.Success) {
                    PaywallUnlockTitle()
                    PremiumFeatureList(
                        premiumFeatures = uiState.premiumFeatures,
                        itemSpacing = portraitFeatureSpacing,
                        iconSize = portraitFeatureIconSize,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PaywallUnlockTitle(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.paywall_what_you_unlock),
        modifier = modifier.semantics { heading() },
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PaywallLandscapeContent(
    uiState: PaywallUiState,
    snackbarHostState: SnackbarHostState,
    actions: PaywallActions,
    dimensions: PaywallLandscapeDimensions,
    foldSplit: WindowFoldPaneSplit?,
) {
    val layoutDirection = LocalLayoutDirection.current
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            /*
             * Why: with a vertical fold the benefits end where the hinge starts and the plans begin where it ends,
             * so nothing to read or tap lies across it. The fold is in window pixels, and this row starts after
             * the start inset.
             */
            val panelModifier = if (foldSplit == null) {
                Modifier
                    .fillMaxWidth(VALUE_PANEL_WIDTH_FRACTION)
                    .widthIn(max = valuePanelMaxWidth)
            } else {
                val startInset = innerPadding.calculateStartPadding(layoutDirection)
                Modifier.width((foldSplit.startPaneWidth - startInset).coerceAtLeast(0.dp))
            }
            PaywallLandscapeValuePanel(
                modifier = panelModifier.fillMaxHeight(),
                premiumFeatures = (uiState as? PaywallUiState.Success)?.premiumFeatures.orEmpty(),
                dimensions = dimensions,
                onBackClick = actions.onBackClick,
            )
            if (foldSplit != null) {
                Spacer(modifier = Modifier.width(foldSplit.foldWidth))
            }
            // Why: the renewal terms must stay readable on a short window or a large font, so the plans scroll.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
            ) {
                if (dimensions.centersPlanBlock) {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Text(
                    modifier = Modifier.padding(
                        start = dimensions.contentPaddingHorizontal,
                        end = dimensions.contentPaddingHorizontal,
                        top = dimensions.contentPaddingTop,
                        bottom = dimensions.headerBottomPadding,
                    ),
                    text = stringResource(R.string.paywall_choose_your_plan),
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = dimensions.headerTitleFontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                PaywallLandscapePlanSection(
                    uiState = uiState,
                    actions = actions,
                    dimensions = dimensions,
                )
                // Why: the terms belong to the button they explain, so they follow it instead of sinking to the edge.
                if (uiState is PaywallUiState.Success) {
                    PaywallLegalFooter(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = dimensions.contentPaddingHorizontal,
                                top = 10.dp,
                                end = dimensions.contentPaddingHorizontal,
                                bottom = dimensions.contentPaddingBottom,
                            ),
                        uiState = uiState,
                        onRestoreClick = actions.onRestoreClick,
                        onLegalLinkClick = actions.onLegalLinkClick,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/*
 * Why: standing like a laptop, the upright half is for reading (what Pro unlocks) and the half lying flat is for
 * touching (the plans, the button and its terms), with nothing across the hinge.
 */
@Composable
private fun PaywallTabletopContent(
    uiState: PaywallUiState,
    snackbarHostState: SnackbarHostState,
    actions: PaywallActions,
    foldTop: Dp,
    foldHeight: Dp,
) {
    val dimensions = PaywallLandscapeDimensions.Compact
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PaywallLandscapeValuePanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((foldTop - innerPadding.calculateTopPadding()).coerceAtLeast(0.dp)),
                premiumFeatures = (uiState as? PaywallUiState.Success)?.premiumFeatures.orEmpty(),
                dimensions = dimensions,
                onBackClick = actions.onBackClick,
            )
            Spacer(modifier = Modifier.height(foldHeight))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
            ) {
                PaywallLandscapePlanSection(
                    uiState = uiState,
                    actions = actions,
                    dimensions = dimensions,
                )
                if (uiState is PaywallUiState.Success) {
                    PaywallLegalFooter(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = dimensions.contentPaddingHorizontal,
                                top = 10.dp,
                                end = dimensions.contentPaddingHorizontal,
                            ),
                        uiState = uiState,
                        onRestoreClick = actions.onRestoreClick,
                        onLegalLinkClick = actions.onLegalLinkClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaywallLandscapePlanSection(
    uiState: PaywallUiState,
    actions: PaywallActions,
    dimensions: PaywallLandscapeDimensions,
) {
    val contentModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = dimensions.contentPaddingHorizontal)
    when (uiState) {
        is PaywallUiState.Success -> {
            SubscriptionPlanRow(
                modifier = contentModifier,
                subscriptionPlans = uiState.subscriptionPlans,
                onPlanSelected = actions.onPlanSelected,
                itemSpacing = dimensions.plansSpacing,
                priceFontSize = dimensions.planPriceFontSize,
                priceUnitFontSize = dimensions.planPriceUnitFontSize,
            )
            StartProButton(
                modifier = contentModifier
                    .padding(top = dimensions.actionButtonTopPadding)
                    .heightIn(min = dimensions.actionButtonHeight),
                isLoading = uiState.isPurchasing,
                priceDescription = selectedPlanPriceText(uiState),
                onClick = actions.onStartProClick,
            )
        }

        PaywallUiState.Loading -> PaywallPlansSkeleton(
            isSideBySide = true,
            itemSpacing = dimensions.plansSpacing,
            modifier = contentModifier,
        )

        PaywallUiState.Error -> PaywallErrorCard(
            onRetryClick = actions.onRetryClick,
            modifier = contentModifier,
        )
    }
}

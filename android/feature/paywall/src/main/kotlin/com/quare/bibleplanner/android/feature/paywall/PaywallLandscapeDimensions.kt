package com.quare.bibleplanner.android.feature.paywall

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class PaywallLandscapeDimensions(
    val panelPaddingStart: Dp,
    val panelPaddingTop: Dp,
    val panelPaddingEnd: Dp,
    val panelPaddingBottom: Dp,
    val panelContentStartPadding: Dp,
    val isHeroBesideBack: Boolean,
    val heroTitleFontSize: TextUnit,
    val heroBottomSpacing: Dp,
    val featureSpacing: Dp,
    val featureIconSize: Dp,
    val contentPaddingHorizontal: Dp,
    val contentPaddingTop: Dp,
    val contentPaddingBottom: Dp,
    val headerTitleFontSize: TextUnit,
    val headerBottomPadding: Dp,
    val centersPlanBlock: Boolean,
    val plansSpacing: Dp,
    val planPriceFontSize: TextUnit,
    val planPriceUnitFontSize: TextUnit,
    val actionButtonTopPadding: Dp,
    val actionButtonHeight: Dp,
) {
    companion object {
        val Compact = PaywallLandscapeDimensions(
            panelPaddingStart = 12.dp,
            panelPaddingTop = 14.dp,
            panelPaddingEnd = 28.dp,
            panelPaddingBottom = 22.dp,
            panelContentStartPadding = 8.dp,
            isHeroBesideBack = true,
            heroTitleFontSize = 20.sp,
            heroBottomSpacing = 14.dp,
            featureSpacing = 10.dp,
            featureIconSize = 20.dp,
            contentPaddingHorizontal = 26.dp,
            contentPaddingTop = 24.dp,
            contentPaddingBottom = 18.dp,
            headerTitleFontSize = 16.sp,
            headerBottomPadding = 14.dp,
            centersPlanBlock = false,
            plansSpacing = 8.dp,
            planPriceFontSize = 18.sp,
            planPriceUnitFontSize = 12.sp,
            actionButtonTopPadding = 14.dp,
            actionButtonHeight = 48.dp,
        )

        val Regular = PaywallLandscapeDimensions(
            panelPaddingStart = 24.dp,
            panelPaddingTop = 20.dp,
            panelPaddingEnd = 44.dp,
            panelPaddingBottom = 44.dp,
            panelContentStartPadding = 20.dp,
            isHeroBesideBack = false,
            heroTitleFontSize = 28.sp,
            heroBottomSpacing = 20.dp,
            featureSpacing = 12.dp,
            featureIconSize = 22.dp,
            contentPaddingHorizontal = 44.dp,
            contentPaddingTop = 0.dp,
            contentPaddingBottom = 26.dp,
            headerTitleFontSize = 16.sp,
            headerBottomPadding = 18.dp,
            centersPlanBlock = true,
            plansSpacing = 8.dp,
            planPriceFontSize = 18.sp,
            planPriceUnitFontSize = 12.sp,
            actionButtonTopPadding = 18.dp,
            actionButtonHeight = 56.dp,
        )
    }
}

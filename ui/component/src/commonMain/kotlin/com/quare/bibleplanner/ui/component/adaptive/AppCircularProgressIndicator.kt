package com.quare.bibleplanner.ui.component.adaptive

import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

// Why: the system activity indicator on iOS and Material's elsewhere; the one seam over Calf for it.
@Composable
fun AppCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.circularColor,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
) {
    PlatformCircularProgressIndicator(
        modifier = modifier,
        color = color,
        strokeWidth = strokeWidth,
    )
}

@Composable
internal expect fun PlatformCircularProgressIndicator(
    modifier: Modifier,
    color: Color,
    strokeWidth: Dp,
)

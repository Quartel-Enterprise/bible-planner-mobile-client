package com.quare.bibleplanner.ui.component.shimmer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp

private const val SHIMMER_CORNER_RADIUS = 8
private const val SWEEP_DURATION_MILLIS = 800
private const val SWEEP_DELAY_MILLIS = 1500
private const val DIMMED_ALPHA = 0.25f
private val bandWidth = 400.dp

/*
 * Why: one band sweeps across the whole window, so every placeholder on screen lights up in step, as
 * compose-shimmer's window-bound shimmer did; a local one because that library doesn't publish for every target.
 */
@Composable
fun Modifier.shimmer(): Modifier {
    val progress = rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = SWEEP_DURATION_MILLIS,
                delayMillis = SWEEP_DELAY_MILLIS,
                easing = LinearEasing,
            ),
        ),
        label = "shimmerProgress",
    )
    val placement = remember { ShimmerPlacement() }
    return onGloballyPositioned { coordinates ->
        placement.xInWindow = coordinates.positionInWindow().x
        placement.windowWidth = coordinates
            .findRootCoordinates()
            .size.width
            .toFloat()
    }.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val bandWidthPx = bandWidth.toPx()
            val bandStart = progress.value * (placement.windowWidth + bandWidthPx) - bandWidthPx - placement.xInWindow
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = DIMMED_ALPHA),
                        Color.White,
                        Color.White.copy(alpha = DIMMED_ALPHA),
                    ),
                    startX = bandStart,
                    endX = bandStart + bandWidthPx,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
}

// Why: written on layout and read on draw only, so moving the band never recomposes.
private class ShimmerPlacement {
    var xInWindow: Float = 0f
    var windowWidth: Float = 0f
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SHIMMER_CORNER_RADIUS.dp),
    color: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .shimmer()
            .background(color),
    )
}

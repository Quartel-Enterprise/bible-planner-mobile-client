package com.quare.bibleplanner.ui.utils

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.offset
import kotlin.math.roundToInt

class MainBottomBarState {
    private val reservations = mutableStateListOf<BottomOverlayReservation>()

    val visibleHeightPx: Float
        get() = reservations.lastOrNull()?.heightPx ?: 0f

    internal fun register(reservation: BottomOverlayReservation) {
        reservations.add(reservation)
    }

    internal fun release(reservation: BottomOverlayReservation) {
        reservations.remove(reservation)
    }
}

val LocalMainBottomBarState = staticCompositionLocalOf { MainBottomBarState() }

@Composable
fun ReserveBottomOverlayHeightEffect(heightPx: () -> Float) {
    val state = LocalMainBottomBarState.current
    val reservation = remember { BottomOverlayReservation() }
    // Why: callers capture plain values (an animated FAB height, a bar height) the first lambda would freeze.
    val currentHeightPx by rememberUpdatedState(heightPx)
    DisposableEffect(state, reservation) {
        state.register(reservation)
        onDispose { state.release(reservation) }
    }
    LaunchedEffect(reservation) {
        snapshotFlow { currentHeightPx() }.collect { height -> reservation.heightPx = height }
    }
}

internal fun getVisibleBarClearancePx(
    barHeightPx: Float,
    heightOffsetPx: Float,
    navigationBarBottomPx: Float,
): Float = maxOf(
    navigationBarBottomPx,
    (barHeightPx + heightOffsetPx).coerceAtLeast(0f),
)

/*
 * Why: the reserved height changes on every frame while a bar hides on scroll, so callers read it in the layout
 * phase through this lambda instead of recomposing on each frame.
 */
@Composable
fun mainContentBottomInsetPx(): () -> Float {
    val state = LocalMainBottomBarState.current
    val navigationBarInsets = WindowInsets.navigationBars
    val density = LocalDensity.current
    return remember(
        state,
        navigationBarInsets,
        density,
    ) {
        { maxOf(navigationBarInsets.getBottom(density).toFloat(), state.visibleHeightPx) }
    }
}

// Why: pads by a height read in the layout phase, so a height that animates relayouts without recomposing.
fun Modifier.bottomPadding(heightPx: () -> Float): Modifier = layout { measurable, constraints ->
    val padding = heightPx().roundToInt().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.offset(vertical = -padding))
    val height = (placeable.height + padding).coerceIn(
        minimumValue = constraints.minHeight,
        maximumValue = constraints.maxHeight,
    )
    layout(
        width = placeable.width,
        height = height,
    ) {
        placeable.place(
            x = 0,
            y = 0,
        )
    }
}

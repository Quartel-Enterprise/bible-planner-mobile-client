package com.quare.bibleplanner.android.navigation.root.scene

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

private val handleWidth = 20.dp
private val gripWidth = 4.dp
private val gripHeight = 32.dp

internal class StudyPanelScene(
    override val key: Any,
    private val mainEntry: NavEntry<NavKey>,
    private val detailEntry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    private val foldSplit: StudyPanelFoldSplit?,
    initialReadingFraction: Float,
    readingFractionRange: ClosedFloatingPointRange<Float>,
    onReadingFractionCommit: (Float) -> Unit,
) : Scene<NavKey> {
    override val entries: List<NavEntry<NavKey>> = listOf(mainEntry, detailEntry)

    override val content: @Composable () -> Unit = {
        if (foldSplit == null) {
            DraggableSplitLayout(
                mainEntry = mainEntry,
                detailEntry = detailEntry,
                initialReadingFraction = initialReadingFraction,
                readingFractionRange = readingFractionRange,
                onReadingFractionCommit = onReadingFractionCommit,
            )
        } else {
            FoldSplitLayout(
                mainEntry = mainEntry,
                detailEntry = detailEntry,
                split = foldSplit,
            )
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as StudyPanelScene

        return key == other.key &&
            mainEntry == other.mainEntry &&
            detailEntry == other.detailEntry &&
            previousEntries == other.previousEntries &&
            foldSplit == other.foldSplit
    }

    override fun hashCode(): Int = key.hashCode() * 31 +
        mainEntry.hashCode() * 31 +
        detailEntry.hashCode() * 31 +
        previousEntries.hashCode() * 31 +
        foldSplit.hashCode()

    override fun toString(): String = "StudyPanelScene(key=$key, mainEntry=$mainEntry, detailEntry=$detailEntry, " +
        "previousEntries=$previousEntries, foldSplit=$foldSplit)"
}

@Composable
private fun DraggableSplitLayout(
    mainEntry: NavEntry<NavKey>,
    detailEntry: NavEntry<NavKey>,
    initialReadingFraction: Float,
    readingFractionRange: ClosedFloatingPointRange<Float>,
    onReadingFractionCommit: (Float) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        var readingFraction by remember(initialReadingFraction) {
            mutableFloatStateOf(initialReadingFraction)
        }
        val totalWidthPx = constraints.maxWidth.toFloat()
        val layoutDirection = LocalLayoutDirection.current
        val dragSign = if (layoutDirection == LayoutDirection.Ltr) 1f else -1f
        val draggableState = rememberDraggableState { deltaPx ->
            if (totalWidthPx > 0f) {
                readingFraction = (readingFraction + dragSign * deltaPx / totalWidthPx)
                    .coerceIn(readingFractionRange)
            }
        }
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(readingFraction)
                    .fillMaxHeight(),
            ) {
                mainEntry.Content()
            }
            DividerHandle(
                draggableState = draggableState,
                onDragStopped = { onReadingFractionCommit(readingFraction) },
            )
            Box(
                modifier = Modifier
                    .weight(1f - readingFraction)
                    .fillMaxHeight(),
            ) {
                detailEntry.Content()
            }
        }
    }
}

// Why: on a foldable opened like a book the hinge is the line between the two panes, so there is nothing to drag.
@Composable
private fun FoldSplitLayout(
    mainEntry: NavEntry<NavKey>,
    detailEntry: NavEntry<NavKey>,
    split: StudyPanelFoldSplit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .width(split.mainPaneWidth)
                .fillMaxHeight(),
        ) {
            mainEntry.Content()
        }
        // Why: a foldable with one continuous screen has a hinge of no width, and the panes still need a line apart.
        if (split.gap > 0.dp) {
            Spacer(modifier = Modifier.width(split.gap))
        } else {
            VerticalDivider()
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            detailEntry.Content()
        }
    }
}

@Composable
private fun DividerHandle(
    draggableState: DraggableState,
    onDragStopped: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(handleWidth)
            .pointerHoverIcon(PointerIcon.Hand)
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                onDragStopped = { onDragStopped() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        VerticalDivider()
        Box(
            modifier = Modifier
                .width(gripWidth)
                .height(gripHeight)
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

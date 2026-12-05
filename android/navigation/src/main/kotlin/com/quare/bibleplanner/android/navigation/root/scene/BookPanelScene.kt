package com.quare.bibleplanner.android.navigation.root.scene

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import com.quare.bibleplanner.android.designsystem.layout.LocalIsInSidePanel
import com.quare.bibleplanner.android.designsystem.layout.LocalSidePanelItemId

internal class BookPanelScene(
    override val key: Any,
    private val listEntry: NavEntry<NavKey>,
    private val detailEntry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    private val listPaneWidth: Dp,
    private val paneGap: Dp,
    bookId: String,
) : Scene<NavKey> {
    private val panelShape = RoundedCornerShape(28.dp)
    private val panelOuterPadding = 16.dp
    private val panelInnerPadding = 8.dp
    override val entries: List<NavEntry<NavKey>> = listOf(listEntry, detailEntry)
    override val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            Box(
                // Why: the panel stands between the list and the window's end edge, so the list doesn't pad for it.
                modifier = Modifier
                    .width(listPaneWidth)
                    .fillMaxHeight()
                    .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.End)),
            ) {
                CompositionLocalProvider(LocalSidePanelItemId provides bookId) {
                    listEntry.Content()
                }
            }
            // Why: a hinge that takes room keeps both panes off it.
            Spacer(modifier = Modifier.width(paneGap))
            val panelInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End,
            )
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .windowInsetsPadding(panelInsets)
                    .padding(
                        start = panelInnerPadding,
                        top = panelInnerPadding,
                        end = panelOuterPadding,
                        bottom = panelOuterPadding,
                    ),
                shape = panelShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                // Why: the panel already sits inside the system bars, so the screen in it doesn't pad for them again.
                Box(modifier = Modifier.consumeWindowInsets(WindowInsets.safeDrawing)) {
                    CompositionLocalProvider(LocalIsInSidePanel provides true) {
                        detailEntry.Content()
                    }
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as BookPanelScene
        return key == other.key &&
            listEntry == other.listEntry &&
            detailEntry == other.detailEntry &&
            previousEntries == other.previousEntries &&
            listPaneWidth == other.listPaneWidth &&
            paneGap == other.paneGap
    }

    override fun hashCode(): Int = key.hashCode() * 31 +
        listEntry.hashCode() * 31 +
        detailEntry.hashCode() * 31 +
        previousEntries.hashCode() * 31

    override fun toString(): String = "BookPanelScene(key=$key, listEntry=$listEntry, detailEntry=$detailEntry, " +
        "previousEntries=$previousEntries)"
}

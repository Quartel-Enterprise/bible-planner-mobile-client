package com.quare.bibleplanner.android.navigation.root.strategy

import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.quare.bibleplanner.android.navigation.BookDetailPaneKey
import com.quare.bibleplanner.android.navigation.BookListPaneKey
import com.quare.bibleplanner.android.navigation.root.scene.BookPanelScene

/*
 * Why: on a wide and tall window a book opens beside the list it was picked from instead of covering it. Going back
 * closes the book and leaves the list, so the list is also what the scene goes back to.
 */
internal class BookPanelSceneStrategy(
    private val isEnabled: Boolean,
    private val listPaneWidth: Dp,
    private val paneGap: Dp,
) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!isEnabled) return null
        val detailEntry = entries.lastOrNull() ?: return null
        val listEntry = entries.getOrNull(entries.lastIndex - 1) ?: return null
        if (BookListPaneKey !in listEntry.metadata) return null
        val bookId = detailEntry.metadata[BookDetailPaneKey] ?: return null
        return BookPanelScene(
            key = listEntry.contentKey,
            listEntry = listEntry,
            detailEntry = detailEntry,
            previousEntries = entries.dropLast(1),
            bookId = bookId,
            listPaneWidth = listPaneWidth,
            paneGap = paneGap,
            onClose = onBack,
        )
    }
}

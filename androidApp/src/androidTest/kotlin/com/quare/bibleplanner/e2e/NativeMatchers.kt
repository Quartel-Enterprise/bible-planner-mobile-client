package com.quare.bibleplanner.e2e

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText

private const val READ_COUNT_SEPARATOR = " / "

/** A chapter row of the native day, which lists a chapter as one "Genesis 1" headline. */
internal fun dayChapterRow(
    book: String,
    chapter: Int,
): SemanticsMatcher = hasText("$book $chapter") and hasClickAction()

/**
 * The read count of the native book screen's progress card: the number right before its " / ", so neither the
 * total nor the read percentage, which the card shows as numbers too, can match it.
 */
internal fun bookReadCount(readChapters: Int): SemanticsMatcher =
    SemanticsMatcher("book read count $readChapters") { node ->
        node.texts() == listOf("$readChapters") && node.nextSibling()?.texts() == listOf(READ_COUNT_SEPARATOR)
    }

private fun SemanticsNode.texts(): List<String> =
    config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text }

private fun SemanticsNode.nextSibling(): SemanticsNode? {
    val siblings = parent?.children.orEmpty()
    return siblings.getOrNull(siblings.indexOfFirst { sibling -> sibling.id == id } + 1)
}

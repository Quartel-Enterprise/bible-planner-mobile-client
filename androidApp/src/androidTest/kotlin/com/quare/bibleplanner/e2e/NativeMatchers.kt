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
 * The read count of the native book screen's progress card: the number whose next text on screen is its " / ", so
 * neither the total nor the read percentage, which the card shows as numbers too, can match it. The count and the
 * " / " sit in different branches of the tree, so it is the next text in the screen's order, not a sibling.
 */
internal fun bookReadCount(readChapters: Int): SemanticsMatcher =
    SemanticsMatcher("book read count $readChapters") { node ->
        node.texts() == listOf("$readChapters") && node.nextTextNode()?.texts() == listOf(READ_COUNT_SEPARATOR)
    }

private fun SemanticsNode.texts(): List<String> =
    config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text }

private fun SemanticsNode.nextTextNode(): SemanticsNode? {
    val textNodes = root().textNodesInOrder()
    return textNodes.getOrNull(textNodes.indexOfFirst { textNode -> textNode.id == id } + 1)
}

private fun SemanticsNode.root(): SemanticsNode = generateSequence(this) { node -> node.parent }.last()

private fun SemanticsNode.textNodesInOrder(): List<SemanticsNode> {
    val self = if (texts().isEmpty()) emptyList() else listOf(this)
    return self + children.flatMap { child -> child.textNodesInOrder() }
}

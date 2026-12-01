package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.books.util.buildVerseReferenceLabel
import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel

/*
 * Why: the SwiftUI annotations and note screens name a passage the way every other screen does ("Genesis 3:1-3, 5"),
 * and Swift reaches a top-level function only through a generated file class name. The leading space is trimmed for
 * the book name that is still empty while the book names load. The study screens label a verse range alone ("1-3")
 * the same way.
 */
object NativeVerseReferences {
    fun getReferenceLabel(
        bookName: String,
        chapterNumber: Int,
        verseNumbers: List<Int>,
    ): String = buildVerseReferenceLabel(
        bookName = bookName,
        chapterNumber = chapterNumber,
        verseNumbers = verseNumbers,
    ).trimStart()

    fun getVerseRangeLabel(
        startVerse: Int,
        endVerse: Int,
    ): String = (startVerse..endVerse).toList().toVerseNumbersLabel()
}

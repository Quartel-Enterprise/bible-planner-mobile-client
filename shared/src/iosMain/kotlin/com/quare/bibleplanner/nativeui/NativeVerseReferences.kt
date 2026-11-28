package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.books.util.buildVerseReferenceLabel

/*
 * Why: the SwiftUI annotations and note screens name a passage the way every other screen does ("Genesis 3:1-3, 5"),
 * and Swift reaches a top-level function only through a generated file class name. The leading space is trimmed for
 * the book name that is still empty while the book names load.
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
}

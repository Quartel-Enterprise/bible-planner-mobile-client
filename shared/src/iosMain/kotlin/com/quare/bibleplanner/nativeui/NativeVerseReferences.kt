package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel

/*
 * Why: the SwiftUI annotations and note screens write a passage's verses the way every other screen does
 * ("1-3, 5"), and Swift reaches a top-level extension on a List only through a generated file class name.
 */
object NativeVerseReferences {
    fun getVerseNumbersLabel(verseNumbers: List<Int>): String = verseNumbers.toVerseNumbersLabel()
}

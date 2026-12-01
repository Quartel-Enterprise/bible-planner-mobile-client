package com.quare.bibleplanner.core.presentation.transition

/*
 * Why: the shared Compose screens and the native Android ones both build these keys until the shared screens are
 * deleted, so they read them from one place instead of two copies that could drift apart.
 */
object SharedElementKeys {
    fun buildBookNameKey(bookName: String): String = "title-$bookName"

    fun buildReadTopBarBookChapterKey(
        bookName: String,
        chapterNumber: Int,
    ): String = "read-top-bar-shared-transition-$bookName-$chapterNumber"
}

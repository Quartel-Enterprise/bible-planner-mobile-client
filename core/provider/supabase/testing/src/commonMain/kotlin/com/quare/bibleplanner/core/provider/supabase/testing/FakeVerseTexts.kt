package com.quare.bibleplanner.core.provider.supabase.testing

// The verses FakeBibleStorage serves for a chapter of a version, the first verse first.
fun interface FakeVerseTexts {
    fun versesOf(
        bibleId: String,
        bookDirectory: String,
        chapter: Int,
    ): List<String>
}

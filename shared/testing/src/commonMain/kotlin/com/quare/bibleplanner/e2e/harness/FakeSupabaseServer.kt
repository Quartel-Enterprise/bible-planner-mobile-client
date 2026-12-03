package com.quare.bibleplanner.e2e.harness

import com.quare.bibleplanner.core.provider.supabase.testing.FakeBibleStorage
import com.quare.bibleplanner.core.provider.supabase.testing.FakeStorageBible
import com.quare.bibleplanner.core.provider.supabase.testing.respondSignedOut
import io.ktor.client.engine.mock.MockEngine

private const val MAX_VERSES_PER_CHAPTER = 176
private const val SIGNED_OUT_MESSAGE = "Signed out in the end-to-end tests"

// Stands in for the Supabase project. Storage serves the Bible versions of FakeBibles, the only
// content the app downloads before it can show a chapter, and every other endpoint answers as a
// signed-out user would see it: nothing to sync, nothing to show.
internal fun fakeSupabaseEngine(): MockEngine {
    val storage = FakeBibleStorage(
        bibles = FakeBibles.versions.map { version ->
            FakeStorageBible(
                id = version.id,
                name = version.name,
                language = version.language,
                country = version.country,
            )
        },
        verseTexts = { bibleId, bookDirectory, chapter ->
            val version = FakeBibles.versions.first { version -> version.id == bibleId }
            (1..MAX_VERSES_PER_CHAPTER).map { verse ->
                FakeBibles.verseText(
                    version = version,
                    bookDirectory = bookDirectory,
                    chapter = chapter,
                    verse = verse,
                )
            }
        },
    )
    return MockEngine { request ->
        storage.respondOrNull(
            scope = this,
            request = request,
        ) ?: respondSignedOut(SIGNED_OUT_MESSAGE)
    }
}

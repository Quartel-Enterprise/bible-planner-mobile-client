package com.quare.bibleplanner.core.provider.supabase.testing

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/*
 * Why: the Storage the app downloads its Bible versions from, faked once for every fake of the whole Supabase project
 * (the end-to-end tests' FakeSupabaseServer, the App Store captures' StoreScreenshotsServer). It serves versions.json,
 * the bucket's version folders, each version's metadata.json and its chapter files. A book file is not found, so the
 * app falls back to the chapter files, which it asks for only for the chapters it has.
 */
class FakeBibleStorage(
    private val bibles: List<FakeStorageBible>,
    private val verseTexts: FakeVerseTexts,
) {
    // Why: null for a request that isn't Storage's, which the fake of the whole project answers itself.
    fun respondOrNull(
        scope: MockRequestHandleScope,
        request: HttpRequestData,
    ): HttpResponseData? {
        val path = request.url.encodedPath
        return when {
            request.method == HttpMethod.Post && path.endsWith(LIST_FOLDERS_PATH) -> scope.respondJson(
                content = createFolders().toString(),
            )

            path.endsWith(MANIFEST_PATH) -> scope.respondJson(content = createManifest().toString())

            path.contains(PUBLIC_BIBLE_PATH) -> respondBibleFile(
                scope = scope,
                segments = path.substringAfter(PUBLIC_BIBLE_PATH).split('/'),
            )

            else -> null
        }
    }

    // Why: <version>/metadata.json, or <version>/<book directory>/<chapter>.json.
    private fun respondBibleFile(
        scope: MockRequestHandleScope,
        segments: List<String>,
    ): HttpResponseData {
        val bible = bibles.firstOrNull { bible -> bible.id == segments.first() } ?: return scope.respondNotFound()
        return when (segments.size) {
            METADATA_SEGMENTS -> scope.respondJson(content = createMetadata(bible).toString())

            CHAPTER_SEGMENTS -> scope.respondJson(
                content = createChapter(
                    bible = bible,
                    bookDirectory = segments[1],
                    chapter = segments[2].removeSuffix(JSON_EXTENSION).toInt(),
                ).toString(),
            )

            else -> scope.respondNotFound()
        }
    }

    private fun createFolders(): JsonArray = buildJsonArray {
        bibles.forEach { bible ->
            add(
                buildJsonObject {
                    put(
                        key = "name",
                        value = bible.id,
                    )
                    listOf("id", "updated_at", "created_at", "last_accessed_at", "metadata").forEach { key ->
                        put(
                            key = key,
                            element = JsonNull,
                        )
                    }
                },
            )
        }
    }

    private fun createManifest(): JsonObject = buildJsonObject {
        put(
            key = "versions",
            element = buildJsonArray { bibles.forEach { bible -> add(createMetadata(bible)) } },
        )
    }

    private fun createMetadata(bible: FakeStorageBible): JsonObject = buildJsonObject {
        put(
            key = "id",
            value = bible.id,
        )
        put(
            key = "name",
            value = bible.name,
        )
        put(
            key = "version",
            value = CONTENT_VERSION,
        )
        put(
            key = "language",
            value = bible.language,
        )
        put(
            key = "country",
            value = bible.country,
        )
        put(
            key = "chapters",
            value = BIBLE_CHAPTERS,
        )
        put(
            key = "size",
            element = JsonNull,
        )
    }

    private fun createChapter(
        bible: FakeStorageBible,
        bookDirectory: String,
        chapter: Int,
    ): JsonObject = buildJsonObject {
        put(
            key = "chapter",
            value = chapter,
        )
        put(
            key = "verses",
            element = buildJsonArray {
                verseTexts
                    .versesOf(
                        bibleId = bible.id,
                        bookDirectory = bookDirectory,
                        chapter = chapter,
                    ).forEachIndexed { index, text ->
                        add(
                            buildJsonObject {
                                put(
                                    key = "number",
                                    value = index + 1,
                                )
                                put(
                                    key = "text",
                                    value = text,
                                )
                                put(
                                    key = "heading",
                                    element = JsonNull,
                                )
                            },
                        )
                    }
            },
        )
    }

    private companion object {
        const val LIST_FOLDERS_PATH = "/storage/v1/object/list/content"
        const val MANIFEST_PATH = "/storage/v1/object/public/content/versions.json"
        const val PUBLIC_BIBLE_PATH = "/storage/v1/object/public/content/bible/"
        const val JSON_EXTENSION = ".json"
        const val METADATA_SEGMENTS = 2
        const val CHAPTER_SEGMENTS = 3
        const val CONTENT_VERSION = "1"
        const val BIBLE_CHAPTERS = 1189
    }
}

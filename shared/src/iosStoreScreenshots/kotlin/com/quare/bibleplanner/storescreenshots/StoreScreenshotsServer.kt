package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.provider.supabase.testing.SseMockEngine
import com.quare.bibleplanner.core.utils.locale.Language
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/*
 * Why: stands in for the Supabase project in the App Store captures, the way FakeSupabaseServer does in the end-to-end
 * tests, so the seed reaches the reader's Bible text and the study's answer through the app's own download and study
 * code. Storage serves StoreScreenshotsBible's versions, a book file at a time; get-day-study answers with
 * StoreScreenshotsStudy's study in the run's language. Everything else answers as a signed-out user sees it, so
 * nothing syncs and nothing reaches a real account.
 */
internal class StoreScreenshotsServer(
    private val language: Language,
) {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    fun createEngine(): HttpClientEngine = SseMockEngine(
        MockEngine { request ->
            val path = request.url.encodedPath
            when {
                request.method == HttpMethod.Post && path.endsWith(
                    LIST_FOLDERS_PATH,
                ) -> respondJson(createFolders().toString())

                path.contains(PUBLIC_BIBLE_PATH) -> respondBibleFile(
                    path.substringAfter(PUBLIC_BIBLE_PATH).split('/'),
                )

                path.endsWith(DAY_STUDY_FUNCTION_PATH) -> respond(
                    content = "event: $COMPLETE_EVENT\ndata: ${StoreScreenshotsStudy.createResponse(language)}\n\n",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.EventStream.toString()),
                )

                else -> respond(
                    content = UNAUTHORIZED_BODY,
                    status = HttpStatusCode.Unauthorized,
                    headers = jsonHeaders,
                )
            }
        },
    )

    // Why: <version>/metadata.json, or <version>/books/<content version>/<book directory>.json.
    private fun MockRequestHandleScope.respondBibleFile(segments: List<String>): HttpResponseData {
        val versionId = segments.first()
        return when {
            versionId !in StoreScreenshotsBible.versionIds -> respondNotFound()

            segments.size == METADATA_SEGMENTS -> respondJson(createMetadata(versionId).toString())

            segments.size == BOOK_SEGMENTS && segments[1] == BOOKS_DIRECTORY -> respondJson(
                createBook(
                    versionId = versionId,
                    bookDirectory = segments[3].removeSuffix(JSON_EXTENSION),
                ).toString(),
            )

            else -> respondNotFound()
        }
    }

    private fun createFolders(): JsonArray = buildJsonArray {
        StoreScreenshotsBible.versionIds.forEach { versionId ->
            add(
                buildJsonObject {
                    put("name", versionId)
                    put("id", JsonNull)
                    put("updated_at", JsonNull)
                    put("created_at", JsonNull)
                    put("last_accessed_at", JsonNull)
                    put("metadata", JsonNull)
                },
            )
        }
    }

    private fun createMetadata(versionId: String): JsonObject {
        val (versionLanguage, country) = StoreScreenshotsBible.localeOf(versionId)
        return buildJsonObject {
            put("id", versionId)
            put("name", StoreScreenshotsBible.nameOf(versionId))
            put("version", CONTENT_VERSION)
            put("language", versionLanguage)
            put("country", country)
            put("chapters", BIBLE_CHAPTERS)
            put("size", JsonNull)
        }
    }

    // Why: every chapter a book can have; the download keeps the ones the book's rows name.
    private fun createBook(
        versionId: String,
        bookDirectory: String,
    ): JsonObject = buildJsonObject {
        put(
            "chapters",
            buildJsonArray {
                (1..MAX_CHAPTERS_PER_BOOK).forEach { chapter ->
                    add(
                        buildJsonObject {
                            put("chapter", chapter)
                            put(
                                "verses",
                                createVerses(
                                    versionId = versionId,
                                    bookDirectory = bookDirectory,
                                    chapter = chapter,
                                ),
                            )
                        },
                    )
                }
            },
        )
    }

    private fun createVerses(
        versionId: String,
        bookDirectory: String,
        chapter: Int,
    ): JsonArray = buildJsonArray {
        val isSample = bookDirectory == StoreScreenshotsBible.SAMPLE_BOOK_DIRECTORY &&
            chapter == StoreScreenshotsBible.SAMPLE_CHAPTER
        val texts = if (isSample) {
            StoreScreenshotsBible.sampleVersesOf(versionId)
        } else {
            listOf("$bookDirectory $chapter:1")
        }
        texts.forEachIndexed { index, text ->
            add(
                buildJsonObject {
                    put("number", index + 1)
                    put("text", text)
                    put("heading", JsonNull)
                },
            )
        }
    }

    private fun MockRequestHandleScope.respondJson(content: String): HttpResponseData = respond(
        content = content,
        status = HttpStatusCode.OK,
        headers = jsonHeaders,
    )

    private fun MockRequestHandleScope.respondNotFound(): HttpResponseData = respond(
        content = NOT_FOUND_BODY,
        status = HttpStatusCode.NotFound,
        headers = jsonHeaders,
    )

    private companion object {
        const val LIST_FOLDERS_PATH = "/storage/v1/object/list/content"
        const val PUBLIC_BIBLE_PATH = "/storage/v1/object/public/content/bible/"
        const val DAY_STUDY_FUNCTION_PATH = "/functions/v1/get-day-study"
        const val COMPLETE_EVENT = "complete"
        const val BOOKS_DIRECTORY = "books"
        const val JSON_EXTENSION = ".json"
        const val METADATA_SEGMENTS = 2
        const val BOOK_SEGMENTS = 4
        const val CONTENT_VERSION = "1"
        const val BIBLE_CHAPTERS = 1189
        const val MAX_CHAPTERS_PER_BOOK = 150
        const val UNAUTHORIZED_BODY = """{"message":"Signed out in the App Store captures"}"""
        const val NOT_FOUND_BODY = """{"message":"Not found"}"""
    }
}

package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.provider.supabase.testing.FakeBibleStorage
import com.quare.bibleplanner.core.provider.supabase.testing.SseMockEngine
import com.quare.bibleplanner.core.provider.supabase.testing.respondSignedOut
import com.quare.bibleplanner.core.utils.locale.Language
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

/*
 * Why: stands in for the Supabase project in the App Store captures, the way FakeSupabaseServer does in the end-to-end
 * tests and with the same fake Storage, so the seed reaches the reader's Bible text and the study's answer through
 * the app's own download and study code. Storage serves StoreScreenshotsBible's versions; get-day-study answers with
 * StoreScreenshotsStudy's study in the run's language. Everything else answers as a signed-out user sees it, so
 * nothing syncs and nothing reaches a real account.
 */
internal class StoreScreenshotsServer(
    private val language: Language,
) {
    private val storage = FakeBibleStorage(
        bibles = StoreScreenshotsBible.bibles,
        verseTexts = StoreScreenshotsBible::versesOf,
    )

    fun createEngine(): HttpClientEngine = SseMockEngine(
        MockEngine { request ->
            storage.respondOrNull(
                scope = this,
                request = request,
            ) ?: if (request.url.encodedPath.endsWith(DAY_STUDY_FUNCTION_PATH)) {
                respond(
                    content = "event: $COMPLETE_EVENT\ndata: ${StoreScreenshotsStudy.createResponse(language)}\n\n",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.EventStream.toString()),
                )
            } else {
                respondSignedOut(SIGNED_OUT_MESSAGE)
            }
        },
    )

    private companion object {
        const val DAY_STUDY_FUNCTION_PATH = "/functions/v1/get-day-study"
        const val COMPLETE_EVENT = "complete"
        const val SIGNED_OUT_MESSAGE = "Signed out in the App Store captures"
    }
}

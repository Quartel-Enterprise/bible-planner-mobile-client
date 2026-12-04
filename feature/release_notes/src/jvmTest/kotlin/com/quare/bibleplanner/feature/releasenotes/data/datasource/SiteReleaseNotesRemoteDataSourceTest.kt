package com.quare.bibleplanner.feature.releasenotes.data.datasource

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

internal class SiteReleaseNotesRemoteDataSourceTest {
    private lateinit var dataSource: SiteReleaseNotesRemoteDataSource
    private lateinit var requests: List<HttpRequestData>

    @Test
    fun `GIVEN the site publishes the feed WHEN fetching THEN returns the body as it came`() = runTest {
        // Given
        prepareScenario(body = FEED)

        // When
        val feed = dataSource.fetchFeed("en")

        // Then
        assertEquals(FEED, feed)
    }

    @Test
    fun `GIVEN english WHEN fetching THEN gets the english feed of the site`() = runTest {
        // Given
        prepareScenario(body = FEED)

        // When
        dataSource.fetchFeed("en")

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("https://bibleplanner.app/release-notes/en.json", request.url.toString())
    }

    @Test
    fun `GIVEN portuguese WHEN fetching THEN gets the portuguese feed of the site`() = runTest {
        // Given
        prepareScenario(body = FEED)

        // When
        dataSource.fetchFeed("pt")

        // Then
        assertEquals("https://bibleplanner.app/release-notes/pt.json", requests.single().url.toString())
    }

    @Test
    fun `GIVEN spanish WHEN fetching THEN gets the spanish feed of the site`() = runTest {
        // Given
        prepareScenario(body = FEED)

        // When
        dataSource.fetchFeed("es")

        // Then
        assertEquals("https://bibleplanner.app/release-notes/es.json", requests.single().url.toString())
    }

    @Test
    fun `GIVEN the site has no feed for the language WHEN fetching THEN there is no feed`() = runTest {
        // Given
        prepareScenario(
            body = HTML_PAGE,
            status = HttpStatusCode.NotFound,
            contentType = "text/html",
        )

        // When
        val feed = dataSource.fetchFeed("es")

        // Then
        assertNull(feed)
    }

    @Test
    fun `GIVEN the site fails WHEN fetching THEN there is no feed`() = runTest {
        // Given
        prepareScenario(
            body = "",
            status = HttpStatusCode.InternalServerError,
        )

        // When
        val feed = dataSource.fetchFeed("en")

        // Then
        assertNull(feed)
    }

    @Test
    fun `GIVEN the site answers its HTML page with a success WHEN fetching THEN returns the page as text`() = runTest {
        // Given
        prepareScenario(
            body = HTML_PAGE,
            contentType = "text/html",
        )

        // When
        val feed = dataSource.fetchFeed("en")

        // Then
        assertEquals(HTML_PAGE, feed)
    }

    @Test
    fun `GIVEN the device is offline WHEN fetching THEN the request fails`() = runTest {
        // Given
        prepareScenario(
            body = FEED,
            error = IOException("offline"),
        )

        // When
        val thrown = runCatching { dataSource.fetchFeed("en") }.exceptionOrNull()

        // Then
        assertIs<IOException>(thrown)
        assertEquals("offline", thrown.message)
    }

    @Test
    fun `GIVEN a client that sends JSON by default WHEN fetching THEN asks with a plain text type`() = runTest {
        // Given
        prepareScenario(body = FEED)

        // When
        dataSource.fetchFeed("en")

        // Then
        assertEquals(
            ContentType.Text.Plain.toString(),
            requests.single().headers[HttpHeaders.ContentType],
        )
    }

    private fun prepareScenario(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        contentType: String = "application/json",
        error: IOException? = null,
    ) {
        val recordedRequests = mutableListOf<HttpRequestData>()
        requests = recordedRequests
        val engine = MockEngine { request ->
            recordedRequests += request
            error?.let { throw it }
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, contentType),
            )
        }
        // The app's client sends every relative request to its API, as this one does.
        val httpClient = HttpClient(engine) {
            defaultRequest {
                url("https://api.example.test")
                contentType(ContentType.Application.Json)
            }
        }
        dataSource = SiteReleaseNotesRemoteDataSource(httpClient)
    }

    private companion object {
        const val FEED =
            """{"releases":[{"version":"2.15.0","beta":false,"date":"2026-11-20","notes":[{"text":"Olá, é novo 🚀","platforms":["all"]}]}]}"""
        const val HTML_PAGE = "<!DOCTYPE html><html><head><title>Bible Planner</title></head><body></body></html>"
    }
}

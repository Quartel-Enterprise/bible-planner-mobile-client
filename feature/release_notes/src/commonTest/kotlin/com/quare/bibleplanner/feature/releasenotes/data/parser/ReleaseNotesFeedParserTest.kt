package com.quare.bibleplanner.feature.releasenotes.data.parser

import com.quare.bibleplanner.feature.releasenotes.data.model.ReleaseNotesFeedNote
import com.quare.bibleplanner.feature.releasenotes.data.model.ReleaseNotesFeedRelease
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class ReleaseNotesFeedParserTest {
    private val parser = ReleaseNotesFeedParser()

    @Test
    fun `GIVEN a feed with two releases WHEN parsing THEN reads every release and note in the order of the feed`() {
        // Given
        val json =
            """
            {
              "releases": [
                {
                  "version": "2.15.0",
                  "beta": true,
                  "date": "2026-11-20",
                  "notes": [
                    { "text": "For everyone", "platforms": ["all"] },
                    { "text": "For phones", "platforms": ["android", "ios"] }
                  ]
                },
                {
                  "version": "2.14.0",
                  "beta": false,
                  "date": "2026-10-02",
                  "notes": [
                    { "text": "For the Mac and the web", "platforms": ["mac", "web"] }
                  ]
                }
              ]
            }
            """.trimIndent()

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(
            listOf(
                ReleaseNotesFeedRelease(
                    version = "2.15.0",
                    isBeta = true,
                    date = LocalDate(
                        year = 2026,
                        month = 11,
                        day = 20,
                    ),
                    notes = listOf(
                        ReleaseNotesFeedNote(
                            text = "For everyone",
                            platforms = listOf("all"),
                        ),
                        ReleaseNotesFeedNote(
                            text = "For phones",
                            platforms = listOf("android", "ios"),
                        ),
                    ),
                ),
                ReleaseNotesFeedRelease(
                    version = "2.14.0",
                    isBeta = false,
                    date = LocalDate(
                        year = 2026,
                        month = 10,
                        day = 2,
                    ),
                    notes = listOf(
                        ReleaseNotesFeedNote(
                            text = "For the Mac and the web",
                            platforms = listOf("mac", "web"),
                        ),
                    ),
                ),
            ),
            releases,
        )
    }

    @Test
    fun `GIVEN unknown keys at every level WHEN parsing THEN ignores them and reads the release`() {
        // Given
        val json =
            """
            {
              "schema": 7,
              "generatedAt": "2030-01-01T00:00:00Z",
              "releases": [
                {
                  "version": "2.15.0",
                  "beta": false,
                  "date": "2026-11-20",
                  "codename": { "name": "Jordan" },
                  "notes": [
                    { "text": "For everyone", "platforms": ["all"], "kind": "feature", "links": ["https://x.test"] }
                  ]
                }
              ]
            }
            """.trimIndent()

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(
            listOf(
                ReleaseNotesFeedRelease(
                    version = "2.15.0",
                    isBeta = false,
                    date = LocalDate(
                        year = 2026,
                        month = 11,
                        day = 20,
                    ),
                    notes = listOf(
                        ReleaseNotesFeedNote(
                            text = "For everyone",
                            platforms = listOf("all"),
                        ),
                    ),
                ),
            ),
            releases,
        )
    }

    @Test
    fun `GIVEN the HTML page of the site WHEN parsing THEN there is no feed`() {
        // Given
        val body = "<!DOCTYPE html><html><head><title>Bible Planner</title></head><body></body></html>"

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN a truncated feed WHEN parsing THEN there is no feed`() {
        // Given
        val body = """{"releases":[{"version":"2.15.0","beta":false,"date":"2026-11-20","notes":[{"text":"For ev"""

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN an empty body WHEN parsing THEN there is no feed`() {
        // Given
        val body = ""

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN a JSON array instead of an object WHEN parsing THEN there is no feed`() {
        // Given
        val body = """[{"version":"2.15.0","notes":[{"text":"For everyone","platforms":["all"]}]}]"""

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN a JSON null WHEN parsing THEN there is no feed`() {
        // Given
        val body = "null"

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN an object without releases WHEN parsing THEN there is no feed`() {
        // Given
        val body = """{"versions":[{"version":"2.15.0"}]}"""

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN releases that are not an array WHEN parsing THEN there is no feed`() {
        // Given
        val body = """{"releases":{"2.15.0":{"notes":[{"text":"For everyone","platforms":["all"]}]}}}"""

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN an empty list of releases WHEN parsing THEN there is no feed`() {
        // Given
        val body = """{"releases":[]}"""

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN only releases that can not be read WHEN parsing THEN there is no feed`() {
        // Given
        val body = """{"releases":["2.15.0",{"beta":false},{"version":"2.14.0"}]}"""

        // When
        val releases = parser.parse(body)

        // Then
        assertNull(releases)
    }

    @Test
    fun `GIVEN a release that is not an object WHEN parsing THEN leaves it out and keeps the others`() {
        // Given
        val json = feedOf(""""2.16.0"""", "[1, 2]", "null", VALID_RELEASE)

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(listOf(VALID_VERSION), releases?.map(ReleaseNotesFeedRelease::version))
    }

    @Test
    fun `GIVEN a release without a version WHEN parsing THEN leaves it out and keeps the others`() {
        // Given
        val json = feedOf(
            """{"beta":false,"date":"2026-11-20","notes":[{"text":"Lost","platforms":["all"]}]}""",
            VALID_RELEASE,
        )

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(listOf(VALID_VERSION), releases?.map(ReleaseNotesFeedRelease::version))
    }

    @Test
    fun `GIVEN a release with a blank version WHEN parsing THEN leaves it out and keeps the others`() {
        // Given
        val json = feedOf(
            """{"version":"  ","notes":[{"text":"Lost","platforms":["all"]}]}""",
            VALID_RELEASE,
        )

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(listOf(VALID_VERSION), releases?.map(ReleaseNotesFeedRelease::version))
    }

    @Test
    fun `GIVEN a release without a notes array WHEN parsing THEN leaves it out and keeps the others`() {
        // Given
        val json = feedOf(
            """{"version":"2.16.0"}""",
            """{"version":"2.15.5","notes":"For everyone"}""",
            VALID_RELEASE,
        )

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(listOf(VALID_VERSION), releases?.map(ReleaseNotesFeedRelease::version))
    }

    @Test
    fun `GIVEN a note that is not an object WHEN parsing THEN leaves it out and keeps the other notes`() {
        // Given
        val json = feedOf(
            """{"version":"2.15.0","notes":["Lost",{"text":"Kept","platforms":["all"]},null]}""",
        )

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(listOf("Kept"), releases?.single()?.notes?.map(ReleaseNotesFeedNote::text))
    }

    @Test
    fun `GIVEN a note without text WHEN parsing THEN leaves it out and keeps the other notes`() {
        // Given
        val json = feedOf(
            """{"version":"2.15.0","notes":[{"platforms":["all"]},{"text":"Kept","platforms":["all"]}]}""",
        )

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(listOf("Kept"), releases?.single()?.notes?.map(ReleaseNotesFeedNote::text))
    }

    @Test
    fun `GIVEN a note without a platforms array WHEN parsing THEN leaves it out and keeps the other notes`() {
        // Given
        val json = feedOf(
            """
            {"version":"2.15.0","notes":[
              {"text":"No platforms"},
              {"text":"Platforms as text","platforms":"all"},
              {"text":"Kept","platforms":["all"]}
            ]}
            """.trimIndent(),
        )

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(listOf("Kept"), releases?.single()?.notes?.map(ReleaseNotesFeedNote::text))
    }

    @Test
    fun `GIVEN a release without the beta flag WHEN parsing THEN it is not a beta`() {
        // Given
        val json = feedOf("""{"version":"2.15.0","notes":[{"text":"Kept","platforms":["all"]}]}""")

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(false, releases?.single()?.isBeta)
    }

    @Test
    fun `GIVEN a release without a date WHEN parsing THEN keeps the release without a date`() {
        // Given
        val json = feedOf("""{"version":"2.15.0","notes":[{"text":"Kept","platforms":["all"]}]}""")

        // When
        val releases = parser.parse(json)

        // Then
        val release = assertNotNull(releases).single()
        assertNull(release.date)
        assertEquals(listOf("Kept"), release.notes.map(ReleaseNotesFeedNote::text))
    }

    @Test
    fun `GIVEN a date in another format WHEN parsing THEN keeps the release without a date`() {
        // Given
        val json = feedOf(
            """{"version":"2.15.0","date":"20/11/2026","notes":[{"text":"Kept","platforms":["all"]}]}""",
        )

        // When
        val releases = parser.parse(json)

        // Then
        val release = assertNotNull(releases).single()
        assertNull(release.date)
        assertEquals(listOf("Kept"), release.notes.map(ReleaseNotesFeedNote::text))
    }

    @Test
    fun `GIVEN a date with a time WHEN parsing THEN keeps the release without a date`() {
        // Given
        val json = feedOf(
            """{"version":"2.15.0","date":"2026-11-20T10:00:00Z","notes":[{"text":"Kept","platforms":["all"]}]}""",
        )

        // When
        val releases = parser.parse(json)

        // Then
        val release = assertNotNull(releases).single()
        assertNull(release.date)
        assertEquals(listOf("Kept"), release.notes.map(ReleaseNotesFeedNote::text))
    }

    @Test
    fun `GIVEN a day that does not exist WHEN parsing THEN keeps the release without a date`() {
        // Given
        val json = feedOf(
            """{"version":"2.15.0","date":"2026-02-30","notes":[{"text":"Kept","platforms":["all"]}]}""",
        )

        // When
        val releases = parser.parse(json)

        // Then
        val release = assertNotNull(releases).single()
        assertNull(release.date)
        assertEquals(listOf("Kept"), release.notes.map(ReleaseNotesFeedNote::text))
    }

    @Test
    fun `GIVEN a date that is not text WHEN parsing THEN keeps the release without a date`() {
        // Given
        val json = feedOf(
            """{"version":"2.15.0","date":20261120,"notes":[{"text":"Kept","platforms":["all"]}]}""",
        )

        // When
        val releases = parser.parse(json)

        // Then
        val release = assertNotNull(releases).single()
        assertNull(release.date)
        assertEquals(listOf("Kept"), release.notes.map(ReleaseNotesFeedNote::text))
    }

    @Test
    fun `GIVEN a version listed twice WHEN parsing THEN keeps its first`() {
        // Given
        val json = feedOf(
            """{"version":"2.15.0","notes":[{"text":"First","platforms":["all"]}]}""",
            """{"version":"2.14.0","notes":[{"text":"Other","platforms":["all"]}]}""",
            """{"version":"2.15.0","notes":[{"text":"Second","platforms":["all"]}]}""",
        )

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(
            listOf("2.15.0" to listOf("First"), "2.14.0" to listOf("Other")),
            releases?.map { release -> release.version to release.notes.map(ReleaseNotesFeedNote::text) },
        )
    }

    @Test
    fun `GIVEN a platform name this version does not know WHEN parsing THEN still reads the note`() {
        // Given
        val json = feedOf("""{"version":"2.15.0","notes":[{"text":"Kept","platforms":["watch","android"]}]}""")

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(
            listOf(
                ReleaseNotesFeedNote(
                    text = "Kept",
                    platforms = listOf("watch", "android"),
                ),
            ),
            releases?.single()?.notes,
        )
    }

    private fun feedOf(vararg releases: String): String = """{"releases":[${releases.joinToString(",")}]}"""

    private companion object {
        const val VALID_VERSION = "2.14.0"
        const val VALID_RELEASE =
            """{"version":"2.14.0","beta":false,"date":"2026-10-02","notes":[{"text":"Kept","platforms":["all"]}]}"""
    }

    @Test
    fun `GIVEN a release with no readable note WHEN parsing THEN leaves it out and keeps the others`() {
        // Given
        val json =
            """
            {"releases":[
              {"version":"2.15.0","date":"2026-11-20","notes":[]},
              {"version":"2.14.0","date":"2026-10-02","notes":[{"words":"Renamed key","platforms":["all"]}]},
              {"version":"2.13.0","date":"2026-09-01","notes":[{"text":"Readable","platforms":["all"]}]}
            ]}
            """.trimIndent()

        // When
        val releases = parser.parse(json)

        // Then
        assertEquals(listOf("2.13.0"), releases?.map(ReleaseNotesFeedRelease::version))
    }
}

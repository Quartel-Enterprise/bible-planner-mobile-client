package com.quare.bibleplanner.feature.releasenotes.data.parser

import com.quare.bibleplanner.feature.releasenotes.data.model.ReleaseNotesFeedNote
import com.quare.bibleplanner.feature.releasenotes.data.model.ReleaseNotesFeedRelease
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/*
 * Why: apps in people's hands read the site's feed for years, so it is read key by key: a key this version doesn't
 * know is skipped, and a release or a note it can't read is left out without taking the others with it.
 */
internal class ReleaseNotesFeedParser {
    // Why: null is "not a feed": the site's HTML page answered with a 200, a truncated body, or a feed with no release.
    fun parse(json: String): List<ReleaseNotesFeedRelease>? = try {
        Json
            .parseToJsonElement(json)
            .let { root -> (root as? JsonObject)?.get(RELEASES_KEY) as? JsonArray }
            ?.mapNotNull(::toReleaseOrNull)
            // Why: every UI keys a card by its version, so one listed twice keeps its first.
            ?.distinctBy(ReleaseNotesFeedRelease::version)
            ?.takeIf(List<ReleaseNotesFeedRelease>::isNotEmpty)
    } catch (_: SerializationException) {
        null
    }

    private fun toReleaseOrNull(element: JsonElement): ReleaseNotesFeedRelease? {
        val release = element as? JsonObject ?: return null
        val version = release.getStringOrNull(VERSION_KEY)?.takeIf(String::isNotBlank) ?: return null
        val notes = (release[NOTES_KEY] as? JsonArray)
            ?.mapNotNull(::toNoteOrNull)
            ?.takeIf(List<ReleaseNotesFeedNote>::isNotEmpty)
            ?: return null
        return ReleaseNotesFeedRelease(
            version = version,
            isBeta = (release[BETA_KEY] as? JsonPrimitive)?.booleanOrNull ?: false,
            date = release.getStringOrNull(DATE_KEY)?.let(::parseDateOrNull),
            notes = notes,
        )
    }

    private fun toNoteOrNull(element: JsonElement): ReleaseNotesFeedNote? {
        val note = element as? JsonObject ?: return null
        val text = note.getStringOrNull(TEXT_KEY)?.takeIf(String::isNotBlank) ?: return null
        val platforms = note[PLATFORMS_KEY] as? JsonArray ?: return null
        return ReleaseNotesFeedNote(
            text = text,
            platforms = platforms.mapNotNull { platform -> (platform as? JsonPrimitive)?.getContentIfString() },
        )
    }

    // Why: a release dated in a way this version can't read still shows its notes, without a date.
    private fun parseDateOrNull(text: String): LocalDate? = try {
        LocalDate.parse(text)
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun JsonObject.getStringOrNull(key: String): String? = (this[key] as? JsonPrimitive)?.getContentIfString()

    private fun JsonPrimitive.getContentIfString(): String? = content.takeIf { isString }

    companion object {
        private const val RELEASES_KEY = "releases"
        private const val VERSION_KEY = "version"
        private const val BETA_KEY = "beta"
        private const val DATE_KEY = "date"
        private const val NOTES_KEY = "notes"
        private const val TEXT_KEY = "text"
        private const val PLATFORMS_KEY = "platforms"
    }
}

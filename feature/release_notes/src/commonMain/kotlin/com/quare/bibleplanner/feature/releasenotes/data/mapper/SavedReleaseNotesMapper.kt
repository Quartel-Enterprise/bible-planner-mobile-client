package com.quare.bibleplanner.feature.releasenotes.data.mapper

import com.quare.bibleplanner.core.date.toDateRepresentation
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesReleaseEntity
import com.quare.bibleplanner.core.provider.room.relation.ReleaseNotesReleaseWithNotes
import com.quare.bibleplanner.core.utils.version.VersionComparator
import com.quare.bibleplanner.feature.releasenotes.data.model.ReleaseNotesFeedRelease
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.generated.ReleaseNotesBuildKonfig
import kotlinx.datetime.LocalDate

internal class SavedReleaseNotesMapper(
    platform: Platform,
) {
    private val appVersion = ReleaseNotesBuildKonfig.APP_VERSION

    // Why: the Mac app is the feed's "mac", as it read the bundled files' "desktop" bucket.
    private val platformName: String = when (platform) {
        Platform.Android -> "android"
        Platform.Ios -> "ios"
        is Platform.Desktop -> "mac"
        Platform.Web -> "web"
    }

    /*
     * Why: a device only ever shows its own platform's notes, so only those are saved, and a release with none of
     * them isn't saved at all. A platform name this version doesn't know matches nothing.
     */
    fun mapToEntities(
        language: String,
        releases: List<ReleaseNotesFeedRelease>,
    ): List<ReleaseNotesReleaseWithNotes> = releases
        .mapNotNull { release ->
            release.notes
                .filter { note -> ALL_PLATFORMS in note.platforms || platformName in note.platforms }
                .takeIf { notes -> notes.isNotEmpty() }
                ?.let { notes -> release to notes }
        }.mapIndexed { releasePosition, (release, notes) ->
            ReleaseNotesReleaseWithNotes(
                release = ReleaseNotesReleaseEntity(
                    id = 0,
                    language = language,
                    position = releasePosition,
                    version = release.version,
                    isBeta = release.isBeta,
                    date = release.date?.toString(),
                ),
                notes = notes.mapIndexed { notePosition, note ->
                    ReleaseNotesNoteEntity(
                        id = 0,
                        releaseId = 0,
                        position = notePosition,
                        text = note.text,
                    )
                },
            )
        }

    /*
     * Why: a beta older than the installed version is left out: either its stable version replaced it, or it never
     * became one, and nobody on a stable version saw it. The beta being run, and the ones ahead, are told.
     */
    fun mapToModels(saved: List<ReleaseNotesReleaseWithNotes>): List<ReleaseNoteModel> = saved
        .filterNot { content ->
            content.release.isBeta && VersionComparator.compare(content.release.version, appVersion) < 0
        }.map { content ->
            ReleaseNoteModel(
                version = content.release.version,
                changes = content.notes
                    .sortedBy(ReleaseNotesNoteEntity::position)
                    .map(ReleaseNotesNoteEntity::text),
                dateRepresentation = content.release.date
                    ?.let(LocalDate::parse)
                    ?.toDateRepresentation(),
            )
        }

    companion object {
        private const val ALL_PLATFORMS = "all"
    }
}

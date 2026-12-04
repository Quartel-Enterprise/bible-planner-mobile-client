package com.quare.bibleplanner.core.provider.room.testing

import com.quare.bibleplanner.core.provider.room.dao.ReleaseNotesDao
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesReleaseEntity
import com.quare.bibleplanner.core.provider.room.relation.ReleaseNotesReleaseWithNotes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeReleaseNotesDao(
    releases: List<ReleaseNotesReleaseWithNotes>,
) : ReleaseNotesDao {
    val releases = MutableStateFlow(releases)

    override fun observeReleases(language: String): Flow<List<ReleaseNotesReleaseWithNotes>> = releases.map { saved ->
        saved.filter { content -> content.release.language == language }
    }

    override suspend fun getFeedLanguage(language: String): String? = releases.value
        .firstOrNull { content -> content.release.language == language }
        ?.release
        ?.feedLanguage

    override suspend fun deleteReleases(language: String) {
        releases.value = releases.value.filterNot { content -> content.release.language == language }
    }

    override suspend fun insertRelease(release: ReleaseNotesReleaseEntity): Long {
        val id = (releases.value.maxOfOrNull { content -> content.release.id } ?: 0) + 1
        releases.value += ReleaseNotesReleaseWithNotes(
            release = release.copy(id = id),
            notes = emptyList(),
        )
        return id
    }

    override suspend fun insertNotes(notes: List<ReleaseNotesNoteEntity>) {
        releases.value = releases.value.map { content ->
            content.copy(notes = content.notes + notes.filter { note -> note.releaseId == content.release.id })
        }
    }
}

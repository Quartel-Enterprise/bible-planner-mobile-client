package com.quare.bibleplanner.core.provider.room.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesReleaseEntity
import com.quare.bibleplanner.core.provider.room.relation.ReleaseNotesReleaseWithNotes
import kotlinx.coroutines.flow.Flow

@Dao
interface ReleaseNotesDao {
    @Transaction
    @Query("SELECT * FROM release_notes_releases WHERE language = :language")
    fun observeReleases(language: String): Flow<List<ReleaseNotesReleaseWithNotes>>

    // Why: the language of the feed the saved releases were read from, English for a language the site has none for.
    @Query("SELECT feedLanguage FROM release_notes_releases WHERE language = :language LIMIT 1")
    suspend fun getFeedLanguage(language: String): String?

    @Query("DELETE FROM release_notes_releases WHERE language = :language")
    suspend fun deleteReleases(language: String)

    @Insert
    suspend fun insertRelease(release: ReleaseNotesReleaseEntity): Long

    @Insert
    suspend fun insertNotes(notes: List<ReleaseNotesNoteEntity>)

    // Why: the releases get their ids here, so the ones passed in, and their notes' releaseId, are ignored.
    @Transaction
    suspend fun replaceReleases(
        language: String,
        releases: List<ReleaseNotesReleaseWithNotes>,
    ) {
        deleteReleases(language)
        releases.forEach { content ->
            val releaseId = insertRelease(
                content.release.copy(
                    id = 0,
                    language = language,
                ),
            )
            insertNotes(
                content.notes.map { note ->
                    note.copy(
                        id = 0,
                        releaseId = releaseId,
                    )
                },
            )
        }
    }
}

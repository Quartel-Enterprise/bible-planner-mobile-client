package com.quare.bibleplanner.feature.releasenotes.domain.repository

import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import kotlinx.coroutines.flow.Flow

interface ReleaseNotesRepository {
    fun observeReleaseNotes(): Flow<List<ReleaseNoteModel>>

    suspend fun refreshReleaseNotes(): Result<Unit>
}

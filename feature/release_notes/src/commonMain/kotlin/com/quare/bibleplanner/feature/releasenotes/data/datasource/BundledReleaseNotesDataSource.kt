package com.quare.bibleplanner.feature.releasenotes.data.datasource

import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel

internal fun interface BundledReleaseNotesDataSource {
    suspend fun readReleaseNotes(language: String): List<ReleaseNoteModel>
}

package com.quare.bibleplanner.feature.releasenotes.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.feature.releasenotes.domain.repository.ReleaseNotesRepository
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.RefreshReleaseNotes

class RefreshReleaseNotesUseCase(
    private val releaseNotesRepository: ReleaseNotesRepository,
) : RefreshReleaseNotes {
    override suspend fun invoke(): Result<Unit> = releaseNotesRepository
        .refreshReleaseNotes()
        .onFailure { error -> Logger.w(error) { "The release notes feed couldn't be refreshed" } }
}

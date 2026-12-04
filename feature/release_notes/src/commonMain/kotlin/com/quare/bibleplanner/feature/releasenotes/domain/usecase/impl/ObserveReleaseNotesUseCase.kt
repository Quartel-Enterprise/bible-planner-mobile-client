package com.quare.bibleplanner.feature.releasenotes.domain.usecase.impl

import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.domain.repository.ReleaseNotesRepository
import com.quare.bibleplanner.feature.releasenotes.domain.usecase.ObserveReleaseNotes
import com.quare.bibleplanner.feature.releasenotes.domain.utils.VersionComparator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ObserveReleaseNotesUseCase(
    private val releaseNotesRepository: ReleaseNotesRepository,
) : ObserveReleaseNotes {
    override fun invoke(): Flow<List<ReleaseNoteModel>> = releaseNotesRepository
        .observeReleaseNotes()
        .map { notes -> notes.sortedWith(VersionComparator.reversed()) }
}

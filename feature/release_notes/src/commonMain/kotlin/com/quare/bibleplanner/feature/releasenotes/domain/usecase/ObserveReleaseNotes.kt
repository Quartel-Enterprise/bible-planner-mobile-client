package com.quare.bibleplanner.feature.releasenotes.domain.usecase

import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveReleaseNotes {
    operator fun invoke(): Flow<List<ReleaseNoteModel>>
}

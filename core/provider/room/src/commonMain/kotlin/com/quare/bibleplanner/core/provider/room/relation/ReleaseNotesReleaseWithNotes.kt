package com.quare.bibleplanner.core.provider.room.relation

import androidx.room3.Embedded
import androidx.room3.Relation
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesReleaseEntity

data class ReleaseNotesReleaseWithNotes(
    @Embedded val release: ReleaseNotesReleaseEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["releaseId"],
    )
    val notes: List<ReleaseNotesNoteEntity>,
)

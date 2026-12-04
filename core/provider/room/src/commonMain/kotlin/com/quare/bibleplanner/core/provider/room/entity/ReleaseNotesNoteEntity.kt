package com.quare.bibleplanner.core.provider.room.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "release_notes_notes",
    foreignKeys = [
        ForeignKey(
            entity = ReleaseNotesReleaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["releaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("releaseId")],
)
data class ReleaseNotesNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val releaseId: Long,
    val position: Int,
    val text: String,
)

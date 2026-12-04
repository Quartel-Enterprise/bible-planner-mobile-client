package com.quare.bibleplanner.core.provider.room.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "release_notes_releases",
    indices = [Index("language")],
)
data class ReleaseNotesReleaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val language: String,
    val feedLanguage: String,
    val version: String,
    val isBeta: Boolean,
    val date: String?,
)

package com.quare.bibleplanner.feature.releasenotes.data.model

import kotlinx.datetime.LocalDate

internal data class ReleaseNotesFeedRelease(
    val version: String,
    val isBeta: Boolean,
    val date: LocalDate?,
    val notes: List<ReleaseNotesFeedNote>,
)

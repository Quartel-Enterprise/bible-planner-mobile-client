package com.quare.bibleplanner.feature.releasenotes.domain.usecase

fun interface RefreshReleaseNotes {
    suspend operator fun invoke(): Result<Unit>
}

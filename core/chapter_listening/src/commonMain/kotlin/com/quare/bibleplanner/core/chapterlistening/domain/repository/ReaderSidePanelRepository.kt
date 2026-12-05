package com.quare.bibleplanner.core.chapterlistening.domain.repository

import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import kotlinx.coroutines.flow.Flow

interface ReaderSidePanelRepository {
    fun observe(): Flow<ReaderSidePanel>

    suspend fun set(panel: ReaderSidePanel)
}

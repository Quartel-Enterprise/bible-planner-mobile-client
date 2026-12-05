package com.quare.bibleplanner.feature.read.fake

import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ReaderSidePanelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeReaderSidePanelRepository(
    initialPanel: ReaderSidePanel,
) : ReaderSidePanelRepository {
    val panel = MutableStateFlow(initialPanel)
    var setError: Throwable? = null

    override fun observe(): Flow<ReaderSidePanel> = panel

    override suspend fun set(panel: ReaderSidePanel) {
        setError?.let { error -> throw error }
        this.panel.value = panel
    }
}

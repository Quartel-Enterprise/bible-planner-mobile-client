package com.quare.bibleplanner.core.chapterlistening.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ReaderSidePanelRepository
import com.quare.bibleplanner.core.datastore.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ReaderSidePanelRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : ReaderSidePanelRepository {
    private val sidePanelKey = stringPreferencesKey("reader_side_panel")

    /*
     * Why: the study is what the panel shows until the person picks listening, and a value no longer known, or a
     * preferences file that cannot be read, reads as it.
     */
    override fun observe(): Flow<ReaderSidePanel> = dataStore.data
        .map { preferences ->
            ReaderSidePanel.entries.firstOrNull { panel -> panel.key == preferences[sidePanelKey] }
                ?: ReaderSidePanel.STUDY
        }.catch { emit(ReaderSidePanel.STUDY) }
        .distinctUntilChanged()

    override suspend fun set(panel: ReaderSidePanel) {
        dataStore.write(
            key = sidePanelKey,
            value = panel.key,
        )
    }
}

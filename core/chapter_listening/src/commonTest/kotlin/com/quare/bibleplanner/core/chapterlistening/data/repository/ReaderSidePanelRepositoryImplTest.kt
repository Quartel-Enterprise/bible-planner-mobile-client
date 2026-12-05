package com.quare.bibleplanner.core.chapterlistening.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReaderSidePanelRepositoryImplTest {
    private lateinit var repository: ReaderSidePanelRepositoryImpl

    @Test
    fun `GIVEN nothing saved WHEN observing THEN the panel shows the study`() = runTest {
        // Given
        prepareScenario()

        // When
        val panel = repository.observe().first()

        // Then
        assertEquals(
            expected = ReaderSidePanel.STUDY,
            actual = panel,
        )
    }

    @Test
    fun `GIVEN listening was chosen WHEN observing THEN reads it back`() = runTest {
        // Given
        prepareScenario()
        repository.set(ReaderSidePanel.LISTEN)

        // When
        val panel = repository.observe().first()

        // Then
        assertEquals(
            expected = ReaderSidePanel.LISTEN,
            actual = panel,
        )
    }

    @Test
    fun `GIVEN a saved value no longer known WHEN observing THEN the panel shows the study`() = runTest {
        // Given
        prepareScenario(preferences = preferencesOf(stringPreferencesKey("reader_side_panel") to "CHAT"))

        // When
        val panel = repository.observe().first()

        // Then
        assertEquals(
            expected = ReaderSidePanel.STUDY,
            actual = panel,
        )
    }

    private fun prepareScenario(preferences: Preferences = emptyPreferences()) {
        repository = ReaderSidePanelRepositoryImpl(FakePreferencesDataStore(preferences))
    }
}

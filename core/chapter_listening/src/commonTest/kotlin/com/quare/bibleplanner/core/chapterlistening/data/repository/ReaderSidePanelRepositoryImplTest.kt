package com.quare.bibleplanner.core.chapterlistening.data.repository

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
    @Test
    fun `GIVEN nothing saved WHEN observing THEN the panel shows the study`() = runTest {
        // Given
        val repository = ReaderSidePanelRepositoryImpl(FakePreferencesDataStore(emptyPreferences()))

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
        val repository = ReaderSidePanelRepositoryImpl(FakePreferencesDataStore(emptyPreferences()))

        // When
        repository.set(ReaderSidePanel.LISTEN)

        // Then
        assertEquals(
            expected = ReaderSidePanel.LISTEN,
            actual = repository.observe().first(),
        )
    }

    @Test
    fun `GIVEN a saved value no longer known WHEN observing THEN the panel shows the study`() = runTest {
        // Given
        val repository = ReaderSidePanelRepositoryImpl(
            FakePreferencesDataStore(preferencesOf(stringPreferencesKey("reader_side_panel") to "CHAT")),
        )

        // When
        val panel = repository.observe().first()

        // Then
        assertEquals(
            expected = ReaderSidePanel.STUDY,
            actual = panel,
        )
    }
}

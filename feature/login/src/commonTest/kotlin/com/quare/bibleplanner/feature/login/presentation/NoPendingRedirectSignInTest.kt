package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import kotlin.test.Test
import kotlin.test.assertNull

internal class NoPendingRedirectSignInTest {
    @Test
    fun `GIVEN a saved provider WHEN taking THEN still returns null`() {
        // Given
        NoPendingRedirectSignIn.save(LoginProvider.GOOGLE)

        // When
        val provider = NoPendingRedirectSignIn.take()

        // Then
        assertNull(provider)
    }
}

package com.quare.bibleplanner.feature.login.presentation

// Why: STARTED when the starter started the sign-in itself, IN_UI when only the login sheet's composition can (native).
enum class SignInStart {
    STARTED,
    IN_UI,
}

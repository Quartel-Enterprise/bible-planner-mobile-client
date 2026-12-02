package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.feature.login.presentation.IdTokenSignIn
import org.koin.mp.KoinPlatform

// Why: the SwiftUI login sheet signs in with the ID token it gets from Apple or Google, through supabase from Koin.
object NativeSocialSignIn {
    fun create(): IdTokenSignIn = KoinPlatform.getKoin().get()
}

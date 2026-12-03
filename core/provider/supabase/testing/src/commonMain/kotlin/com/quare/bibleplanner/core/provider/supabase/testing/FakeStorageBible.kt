package com.quare.bibleplanner.core.provider.supabase.testing

// A Bible version FakeBibleStorage serves, as its metadata.json names it.
data class FakeStorageBible(
    val id: String,
    val name: String,
    val language: String,
    val country: String,
)

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.loginSyncNudge)
    implementation(projects.core.model)
}

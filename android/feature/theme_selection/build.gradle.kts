plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.preferences.themeSelection)
    implementation(projects.core.model)
    implementation(libs.compose.materialIconsExtended)
}

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.inAppUpdate)
    implementation(projects.core.model)
    implementation(libs.compose.materialIconsExtended)
}

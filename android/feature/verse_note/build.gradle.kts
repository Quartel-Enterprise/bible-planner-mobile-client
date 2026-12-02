plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.verse.addNote)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(libs.compose.materialIconsExtended)
}

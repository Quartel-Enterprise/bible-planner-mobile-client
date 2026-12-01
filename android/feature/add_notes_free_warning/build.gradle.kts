plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.addNotesFreeWarning)
    implementation(projects.core.model)
}

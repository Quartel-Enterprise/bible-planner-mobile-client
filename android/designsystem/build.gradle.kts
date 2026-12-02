plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    /*
     * Why: no native code reads :ui:utils any more, and TrackedViewModel and UiEvent now come from
     * :core:presentation. A later step drops it once the native modules are checked to build without it.
     */
    api(projects.ui.utils)
    implementation(projects.core.utils)
    implementation(projects.core.presentation)
    implementation(libs.compose.materialIconsExtended)
    implementation(projects.core.date)
    implementation(projects.core.verseAnnotations)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.datetime)

    testImplementation(libs.kotlin.test.junit)
}

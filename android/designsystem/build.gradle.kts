plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    /*
     * Why: no native code reads :ui:utils any more, but the shared ViewModels the screens call extend its
     * TrackedViewModel and UiEvent, which the compiler must see until they move to :core:presentation.
     */
    api(projects.ui.utils)
    // Why: AppTheme takes the app's Theme and ContrastType, and the font families map its ReaderFont and ShareCardFont.
    api(projects.core.model)
    implementation(projects.core.utils)
    implementation(projects.core.presentation)
    implementation(libs.compose.materialIconsExtended)
    implementation(projects.core.date)
    implementation(projects.core.verseAnnotations)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.datetime)

    testImplementation(libs.kotlin.test.junit)
}

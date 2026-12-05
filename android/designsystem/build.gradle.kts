plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    // Why: AppTheme takes the app's Theme and ContrastType, and the font families map its ReaderFont and ShareCardFont.
    api(projects.core.model)
    implementation(projects.core.utils)
    implementation(projects.core.presentation)
    implementation(libs.compose.materialIconsExtended)
    implementation(projects.core.date)
    implementation(projects.core.verseAnnotations)
    implementation(libs.coil.compose)
    implementation(libs.compose.shimmer)
    implementation(libs.kotlinx.datetime)
    // Why: the screens read the hinge of a foldable to keep panes off it.
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.window)

    testImplementation(libs.kotlin.test.junit)
}

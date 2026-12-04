import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.books)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.compose.shimmer)
    // Book group and testament titles stay in the shared Compose resources instead of being duplicated.
    implementation(libs.compose.components.resources)

    testImplementation(libs.kotlin.test.junit)
}

configurePlayStoreScreenshots()

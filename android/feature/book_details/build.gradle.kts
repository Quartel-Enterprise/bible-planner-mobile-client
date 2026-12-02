import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.bookDetails)
    implementation(projects.core.model)
    implementation(projects.core.books)
    // Book names, group titles and synopses stay in the shared Compose resources instead of being duplicated.
    implementation(libs.compose.components.resources)
}

// Why: the README grid shows this screen, though no store listing does.
configurePlayStoreScreenshots(screenshotsName = "android_book_details")

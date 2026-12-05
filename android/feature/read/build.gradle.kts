import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.read)
    implementation(projects.feature.dayReadingComplete)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(projects.core.chapterListening)
    implementation(projects.core.chapterStudy)
    implementation(projects.core.verseAnnotations)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.quare.loadable)
}

configurePlayStoreScreenshots()

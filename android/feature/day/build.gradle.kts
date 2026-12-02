import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.day)
    // Why: the day study card keeps its Compose Multiplatform version until the study screens move to native.
    implementation(projects.feature.dayStudy)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(projects.core.utils)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.kotlinx.datetime)

    // Why: the app root draws the native screens inside the shared theme's colors, so the store shots do too.
    testImplementation(projects.ui.theme)
    // Why: the study card's quota is a Loadable.
    testImplementation(libs.quare.loadable)
}

configurePlayStoreScreenshots(screenshotsName = "android_day")

import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.chat)
    implementation(projects.core.model)
    implementation(projects.core.date)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.compose.shimmer)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kermit)

    // Why: the app root draws the native screens inside the shared theme's colors, so the store shots do too.
    testImplementation(projects.ui.theme)
}

configurePlayStoreScreenshots(screenshotsName = "android_chat")

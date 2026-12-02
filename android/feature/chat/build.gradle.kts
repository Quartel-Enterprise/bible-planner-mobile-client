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
}

configurePlayStoreScreenshots(screenshotsName = "android_chat")

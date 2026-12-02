import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.dayStudy)
    implementation(projects.core.model)
    implementation(projects.core.dayStudy)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.quare.loadable)

    // Why: the sample study says which platform it is drawn on.
    testImplementation(projects.core.provider.platform)
}

configurePlayStoreScreenshots(screenshotsName = "android_day_study")

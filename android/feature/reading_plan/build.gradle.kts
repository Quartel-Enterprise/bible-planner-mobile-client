import com.bibleplanner.buildlogic.configurePlayStoreScreenshots

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    implementation(projects.feature.readingPlan)
    implementation(projects.core.model)
    implementation(projects.core.books)
    implementation(projects.core.utils)
    implementation(projects.ui.utils)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.kotlinx.datetime)
    implementation(libs.compose.shimmer)
    // Book and month names stay in the shared Compose resources instead of being duplicated.
    implementation(libs.compose.components.resources)

    // Why: the app root draws the native screens inside the shared theme's colors, so the store shots do too.
    testImplementation(projects.ui.theme)
    // Why: the sample plan numbers its days the way the plan does.
    testImplementation(projects.core.plan)
}

configurePlayStoreScreenshots(screenshotsName = "android_reading_plan")

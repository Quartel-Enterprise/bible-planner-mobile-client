plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    // Why: AppModalBottomSheet hands its content a SheetCloseGuard, so every screen using it needs that type.
    api(projects.ui.utils)
    implementation(projects.core.utils)
    implementation(projects.core.presentation)
    implementation(libs.compose.materialIconsExtended)
    implementation(projects.core.date)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.datetime)
}

plugins {
    alias(libs.plugins.bibleplanner.android.compose)
}

dependencies {
    api(libs.navigation3.runtime)

    // Root navigation display
    implementation(projects.core.model)
    implementation(projects.core.presentation)
    implementation(projects.core.provider.analytics)
    implementation(projects.android.designsystem)
    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.compose)
    implementation(libs.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodelNavigation3)
}
